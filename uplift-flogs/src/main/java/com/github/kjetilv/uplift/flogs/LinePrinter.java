package com.github.kjetilv.uplift.flogs;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

/// Writes each line and a newline to a stream, as UTF-8, with one write call. The default printer of flogs
/// is [#stdout()].
///
/// The line and the newline are encoded into one buffer, so that each line is one system call and lines
/// from different threads do not mix. The buffer is used again for the next line. A line that needs more
/// than [#MAX_REUSED] bytes gets its own buffer, which is not kept.
///
/// A line shorter than [#WINDOW] chars is encoded by [String#getBytes(Charset)]. A longer line, such as a
/// line with a stack trace, is encoded by a [CharsetEncoder], in windows of [#WINDOW] chars. The UTF-8
/// encoding in the JDK uses a fast ASCII loop only until the first char that is not ASCII, and a slow loop for
/// the rest of the input. Each window starts the fast loop again. Without windows, one char such as `å` in
/// the message makes the encoding of the full stack trace after it slow. The two ways give the same bytes.
/// Malformed input, such as a lone surrogate, is written as `?`.
///
/// [#stdout()] writes to the file descriptor of stdout directly. It does not use [System#out], so
/// [System#setOut(PrintStream)] does not change where it writes, and the encoding is always UTF-8. A line from
/// an other writer to stdout, such as [System#out], can come between two lines from this printer, but not
/// inside one.
///
/// The stream is a [FileOutputStream] and not a [java.nio.channels.FileChannel]: an interrupt of the
/// logging thread closes a channel, and stdout would then be closed for all threads.
public final class LinePrinter implements Consumer<String> {
    /// @return The printer for stdout. The same instance for each call.
    public static LinePrinter stdout() {
        return STDOUT;
    }

    private final OutputStream out;
    private final Lock lock = new ReentrantLock();
    private final CharsetEncoder encoder = UTF_8.newEncoder()
            .onMalformedInput(CodingErrorAction.REPLACE)
            .onUnmappableCharacter(CodingErrorAction.REPLACE);
    private byte[] buffer = new byte[INITIAL];
    private char[] chars = new char[0];

    /// @param out Stream, not null. The printer does not buffer and does not close it.
    public LinePrinter(OutputStream out) {
        this.out = Objects.requireNonNull(out, "out");
    }

    /// @param line Line, may be null
    /// @throws UncheckedIOException If the write fails
    @Override
    public void accept(String line) {
        var text = String.valueOf(line);
        if (text.length() < WINDOW) {
            writeShort(text.getBytes(UTF_8));
        } else {
            writeLong(text);
        }
    }

    private void writeShort(byte[] bytes) {
        var length = bytes.length + 1;
        lock.lock();
        try {
            var target = length <= buffer.length ? buffer : grow(length);
            System.arraycopy(bytes, 0, target, 0, bytes.length);
            target[bytes.length] = '\n';
            out.write(target, 0, length);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write line of " + length + " bytes", e);
        } finally {
            lock.unlock();
        }
    }

    private void writeLong(String text) {
        var length = text.length() + 1;
        lock.lock();
        try {
            var source = length <= chars.length ? chars : chars(length);
            text.getChars(0, length - 1, source, 0);
            source[length - 1] = '\n';
            var encoded = encode(CharBuffer.wrap(source, 0, length), length);
            out.write(encoded.array(), 0, encoded.position());
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write line of " + length + " chars", e);
        } finally {
            lock.unlock();
        }
    }

    /// Call only with the lock.
    ///
    /// @param source Chars to encode, the full line and the newline
    /// @param length Number of chars
    /// @return A buffer with the bytes from index 0 to its position
    private ByteBuffer encode(CharBuffer source, int length) {
        var target = ByteBuffer.wrap(length <= buffer.length ? buffer : grow(length));
        encoder.reset();
        var limit = Math.min(WINDOW, length);
        while (true) {
            source.limit(limit);
            if (encoder.encode(source, target, limit == length).isOverflow()) {
                target = larger(target);
            } else if (limit == length) {
                break;
            } else {
                limit = Math.min(limit + WINDOW, length);
            }
        }
        while (encoder.flush(target).isOverflow()) {
            target = larger(target);
        }
        return target;
    }

    /// Call only with the lock.
    ///
    /// @return A buffer with twice the capacity, with the same bytes and position
    private ByteBuffer larger(ByteBuffer target) {
        var position = target.position();
        var array = grow(target.capacity() * 2);
        System.arraycopy(target.array(), 0, array, 0, position);
        return ByteBuffer.wrap(array).position(position);
    }

    /// Call only with the lock.
    ///
    /// @return A buffer of at least this length. The buffer is kept if the length is not over [#MAX_REUSED].
    private byte[] grow(int length) {
        return length > MAX_REUSED ? new byte[length] : (buffer = new byte[clamped(length)]);
    }

    @SuppressWarnings("IntegerMultiplicationImplicitCastToLong")
    private int clamped(int length) {
        return Math.clamp(buffer.length * 2, length, MAX_REUSED);
    }

    /// Call only with the lock.
    ///
    /// @return A char array of at least this length. The array is kept if the length is not over
    ///     [#MAX_REUSED].
    private char[] chars(int length) {
        return length > MAX_REUSED ? new char[length] : (chars = new char[length]);
    }

    private static final int INITIAL = 1024;
    private static final int MAX_REUSED = 64 * 1024;
    private static final int WINDOW = 1024;
    private static final LinePrinter STDOUT = new LinePrinter(new FileOutputStream(FileDescriptor.out));

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + out + "]";
    }
}
