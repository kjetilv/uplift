package com.github.kjetilv.uplift.json.io.source;

import module java.base;

import com.github.kjetilv.uplift.json.ReadException;

/// Window over input bytes, and storage for the current lexeme. Does not depend on the format of the input.
/// Lexers for a format extend this class.
///
/// Input in a byte array is scanned in place, see [#AbstractByteWindow(byte\[\], int, int)]. Streaming input
/// comes from a [ByteInput], see [#AbstractByteWindow(ByteInput)]. The window is then a buffer, refilled as it
/// is consumed.
///
/// The lexeme is a range of an array: of the window if the lexeme lies in it, otherwise of a separate buffer
/// that collects its bytes. A lexeme is valid until the next call to the lexer.
///
/// The fields are package-private, not private, so that the scanning loops of the lexers access them
/// directly.
public abstract class AbstractByteWindow {
    protected final byte[] buf;
    protected final boolean streaming;
    protected int pos;
    protected int limit;
    /// Bytes collected for a lexeme that does not lie in the window
    protected byte[] collected = NO_BYTES;
    /// Number of bytes in [#collected]
    protected int index;
    protected byte[] lexemeBytes = NO_BYTES;
    protected int lexemeOffset;
    protected int lexemeLength;
    private final ByteInput input;
    private boolean exhausted;
    /// Offset in the input of `buf[0]`
    private long base;

    /// Streaming input
    ///
    /// @param input Input
    protected AbstractByteWindow(ByteInput input) {
        this.input = Objects.requireNonNull(input, "input");
        this.buf = new byte[BUFFER_SIZE];
        this.streaming = true;
        skipByteOrderMark();
    }

    /// Input in an array, scanned in place
    ///
    /// @param bytes  Input
    /// @param offset Start of input
    /// @param length Length of input
    protected AbstractByteWindow(byte[] bytes, int offset, int length) {
        Objects.checkFromIndexSize(offset, length, bytes.length);
        this.input = null;
        this.buf = bytes;
        this.streaming = false;
        this.pos = offset;
        this.limit = offset + length;
        this.base = -offset;
        skipByteOrderMark();
    }

    /// @return Approximate byte offset of the next unread byte
    public long position() {
        return base + pos;
    }

    /// Refills the window if it is consumed. Unlike [#peek()], this tells the end of input from a 0 byte.
    ///
    /// @return true iff `buf[pos]` is the next byte
    protected final boolean available() {
        return pos < limit || fill();
    }

    /// @return Next byte without consuming it, or 0 at the end of input
    final byte peek() {
        return pos < limit || fill() ? buf[pos] : 0;
    }

    /// @return Next byte, or 0 at the end of input
    final byte next() {
        return pos < limit || fill() ? buf[pos++] : 0;
    }

    /// Replaces a consumed window with new input.
    ///
    /// @return true iff there is input
    protected final boolean fill() {
        if (!streaming || exhausted) {
            return false;
        }
        base += limit;
        pos = 0;
        limit = 0;
        while (true) {
            var read = input.read(buf, 0, buf.length);
            if (read < 0) {
                exhausted = true;
                return false;
            }
            if (read > 0) {
                limit = read;
                return true;
            }
        }
    }

    /// Appends a range of the window to the collected bytes.
    protected final void append(int from, int to) {
        var length = to - from;
        ensureCapacity(length);
        System.arraycopy(buf, from, collected, index, length);
        index += length;
    }

    /// Appends a range of the window to the collected bytes, and makes the collected bytes the lexeme
    protected final void collect(int from, int to) {
        append(from, to);
        lexeme(collected, 0, index);
    }

    /// Sets the lexeme. The array reference is written only when it changes, since this runs for every token.
    protected final void lexeme(byte[] bytes, int offset, int length) {
        if (lexemeBytes != bytes) {
            lexemeBytes = bytes;
        }
        lexemeOffset = offset;
        lexemeLength = length;
    }

    protected final void add(byte b) {
        ensureCapacity(1);
        collected[index++] = b;
    }

    final void fail(String msg) {
        throw new ReadException(msg, "<" + new String(collected, 0, index, StandardCharsets.UTF_8) + ">", position());
    }

    private void ensureCapacity(int extra) {
        var needed = index + extra;
        if (needed > collected.length) {
            collected = Arrays.copyOf(collected, Math.max(needed, Math.max(MIN_COLLECTED, collected.length * 2)));
        }
    }

    private void skipByteOrderMark() {
        if (peek() == BOM_1) {
            pos++;
            if (next() != BOM_2 || next() != BOM_3) {
                fail("Invalid byte order mark");
            }
        }
    }

    static final byte[] NO_BYTES = new byte[0];
    private static final int BUFFER_SIZE = 8192;
    private static final int MIN_COLLECTED = 64;

    @SuppressWarnings("NumericCastThatLosesPrecision")
    private static final byte BOM_1 = (byte) 0xEF;

    @SuppressWarnings("NumericCastThatLosesPrecision")
    private static final byte BOM_2 = (byte) 0xBB;

    @SuppressWarnings("NumericCastThatLosesPrecision")
    private static final byte BOM_3 = (byte) 0xBF;

    @Override
    public String toString() {
        var from = Math.max(0, pos - 10);
        var to = Math.min(limit, pos + 2);
        return getClass().getSimpleName() + "[<"
                + new String(buf, from, Math.max(0, pos - from), StandardCharsets.ISO_8859_1) + "><"
                + new String(buf, pos, Math.max(0, to - pos), StandardCharsets.ISO_8859_1) + ">]";
    }
}
