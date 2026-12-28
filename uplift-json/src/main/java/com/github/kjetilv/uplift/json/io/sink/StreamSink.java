package com.github.kjetilv.uplift.json.io.sink;

import static com.github.kjetilv.uplift.json.io.sink.JsonStrings.hex;

import module java.base;

/// Writes to an output stream through a buffer. The buffer is written to the stream when it is full and
/// on [#close()], so the sink must be closed. The stream itself is not closed.
///
/// For UTF-8, short ASCII strings are written straight into the buffer. Other strings are encoded with
/// [String#getBytes(Charset)], which the JVM optimizes. The bytes are then scanned eight at a time for
/// characters that need JSON escapes, and runs without escapes are copied as they are. Field names are
/// encoded once and kept, see [EncodedFields]. Numbers and booleans are written without allocation.
/// Other charsets are encoded with [String#getBytes(Charset)].
///
/// Not thread-safe. This class holds mutable state, since it is the inner loop of all stream writes.
public final class StreamSink extends AbstractEncodingSink {
    private final OutputStream outputStream;
    private final boolean utf8;
    private final byte[] buffer;
    private int position;
    private long flushed;
    /// Encodes long and quoted CSV cells. Created on the first CSV cell, and reused for all cells
    private Utf8Cells cells;

    /// Sink with a small buffer, for output such as one JSON object
    ///
    /// @param outputStream Output
    /// @param charset      Charset, or null for UTF-8
    public StreamSink(OutputStream outputStream, Charset charset) {
        this(outputStream, charset, DEFAULT_BUFFER_SIZE);
    }

    /// @param outputStream Output
    /// @param charset      Charset, or null for UTF-8
    /// @param bufferSize   Number of bytes to collect before a write to the stream. A larger buffer is better for
    ///                     output with many rows
    public StreamSink(OutputStream outputStream, Charset charset, int bufferSize) {
        super(charset);
        if (bufferSize < MIN_BUFFER_SIZE) {
            throw new IllegalArgumentException("bufferSize must be >= " + MIN_BUFFER_SIZE + ": " + bufferSize);
        }
        this.outputStream = Objects.requireNonNull(outputStream, "outputStream");
        this.utf8 = isUtf8();
        this.buffer = new byte[bufferSize];
    }

    @Override
    public void accept(boolean bool) {
        if (utf8) {
            write(bool ? TRUE : FALSE);
        } else {
            super.accept(bool);
        }
    }

    @Override
    public void accept(long value) {
        if (value == Long.MIN_VALUE || !utf8) {
            accept(Long.toString(value));
            return;
        }
        ensure(MAX_LONG_LENGTH);
        var remaining = value;
        if (remaining < 0) {
            buffer[position++] = '-';
            remaining = -remaining;
        }
        var end = position + digits(remaining);
        for (var i = end - 1; i >= position; i--) {
            buffer[i] = (byte) ('0' + remaining % 10);
            remaining /= 10;
        }
        position = end;
    }

    @Override
    public void accept(char c) {
        if (utf8 && c < 0x80) {
            ensure(1);
            buffer[position++] = (byte) c;
        } else {
            accept(JsonStrings.string(c));
        }
    }

    @Override
    public void acceptEscaped(String string) {
        if (utf8) {
            if (!writeShortAscii(string, true)) {
                writeEscaped(string.getBytes(StandardCharsets.UTF_8));
            }
        } else {
            accept(JsonStrings.escape(string));
        }
    }

    @Override
    public void acceptQuoted(String string) {
        if (utf8) {
            accept('"');
            acceptEscaped(string);
            accept('"');
        } else {
            super.acceptQuoted(string);
        }
    }

    @Override
    public void acceptField(String field) {
        if (utf8) {
            write(EncodedFields.UTF_8_BYTES.get(field));
        } else {
            super.acceptField(field);
        }
    }

    /// With UTF-8, encodes the cell straight into the buffer, without [String#getBytes(Charset)]. A short cell
    /// without quotes goes through [#accept(String)].
    @Override
    public void acceptCsv(String value, char separator) {
        if (!utf8 || value.isEmpty()) {
            super.acceptCsv(value, separator);
            return;
        }
        if (cells == null) {
            cells = new Utf8Cells();
        }
        writeCsvCell(this, value, separator, cells);
    }

    @Override
    public void close() {
        flush();
    }

    @Override
    public void accept(String string) {
        if (!utf8 || !writeShortAscii(string, false)) {
            write(string.getBytes(charset()));
        }
    }

    @Override
    public long length() {
        return flushed + position;
    }

    /// Writes a short ASCII string straight into the buffer, without allocation. For short strings, such as
    /// punctuation, map keys and small values, this is faster than [String#getBytes(Charset)] and a scan.
    ///
    /// @param string String
    /// @param escape Whether to apply [JSON escapes][JsonStrings#escape(String)]
    /// @return false if nothing was written, because the string is long or has a char that is not ASCII
    private boolean writeShortAscii(String string, boolean escape) {
        var length = string.length();
        if (length > MAX_SHORT_LENGTH) {
            return false;
        }
        ensure(length * MAX_ESCAPE_LENGTH);
        var start = position;
        for (var i = 0; i < length; i++) {
            var c = string.charAt(i);
            if (c >= 0x80) {
                position = start;
                return false;
            }
            if (escape && JsonStrings.needsEscape(c)) {
                writeEscape(c);
            } else {
                buffer[position++] = (byte) c;
            }
        }
        return true;
    }

    /// Writes UTF-8 bytes of string content, with [JSON escapes][JsonStrings#escape(String)]. Runs of bytes
    /// that need no escape are copied as they are.
    ///
    /// @param bytes UTF-8 bytes, as [String#getBytes(Charset)] returns them: unpaired surrogates are `?`
    private void writeEscaped(byte[] bytes) {
        var start = 0;
        while (true) {
            var escape = JsonStrings.firstEscape(bytes, start, bytes.length);
            write(bytes, start, escape);
            if (escape == bytes.length) {
                return;
            }
            ensure(MAX_ESCAPE_LENGTH);
            writeEscape((char) bytes[escape]);
            start = escape + 1;
        }
    }

    private void writeEscape(char c) {
        var shortEscape = JsonStrings.shortEscape(c);
        buffer[position++] = '\\';
        if (shortEscape == null) {
            buffer[position++] = 'u';
            buffer[position++] = '0';
            buffer[position++] = '0';
            buffer[position++] = (byte) hex(c >> 4);
            buffer[position++] = (byte) hex(c & 0xF);
        } else {
            buffer[position++] = (byte) shortEscape.charAt(1);
        }
    }

    private void write(byte[] bytes) {
        write(bytes, 0, bytes.length);
    }

    /// Writes a range of bytes. A range larger than the buffer goes straight to the stream, after the buffer.
    ///
    /// @param bytes Bytes
    /// @param from  Start index
    /// @param to    End index, exclusive
    private void write(byte[] bytes, int from, int to) {
        var length = to - from;
        if (length > buffer.length - position) {
            flush();
            if (length > buffer.length) {
                writeOut(bytes, from, length);
                return;
            }
        }
        System.arraycopy(bytes, from, buffer, position, length);
        position += length;
    }

    private void ensure(int length) {
        if (length > buffer.length - position) {
            flush();
        }
    }

    private void flush() {
        if (position > 0) {
            writeOut(buffer, 0, position);
            position = 0;
        }
    }

    private void writeOut(byte[] bytes, int offset, int length) {
        try {
            outputStream.write(bytes, offset, length);
            flushed += length;
        } catch (Exception e) {
            throw new IllegalStateException(this + " failed to write " + length + " bytes", e);
        }
    }

    private static final int DEFAULT_BUFFER_SIZE = 512;
    /// Longest escape: a six-character unicode escape
    private static final int MAX_ESCAPE_LENGTH = 6;
    /// Longest string for [#writeShortAscii(String, boolean)]. Its worst case, all escapes, fits in
    /// the smallest buffer.
    private static final int MAX_SHORT_LENGTH = 32;
    /// Number of chars to encode at a time. Larger than most cells, and small enough for short documents
    private static final int CHUNK_LENGTH = 512;
    private static final int MIN_BUFFER_SIZE = MAX_SHORT_LENGTH * MAX_ESCAPE_LENGTH;
    private static final byte[] TRUE = Canonical.TRUE.getBytes(StandardCharsets.UTF_8);
    private static final byte[] FALSE = Canonical.FALSE.getBytes(StandardCharsets.UTF_8);
    /// Sign and 19 digits
    private static final int MAX_LONG_LENGTH = 20;

    private static int digits(long value) {
        var digits = 1;
        for (var remaining = value; remaining >= 10; remaining /= 10) {
            digits++;
        }
        return digits;
    }

    /// Encodes ranges of strings as UTF-8 into the buffer. The chars are copied in chunks with
    /// [String#getChars(int, int, char\[\], int)], and encoded with the JDK encoder, which has a fast path for
    /// arrays. A surrogate without its pair becomes `?`, as with [String#getBytes(Charset)].
    ///
    /// The encoder, the chunk and the views are reused, so that a cell allocates nothing.
    private final class Utf8Cells implements Encoder {
        private final CharsetEncoder encoder = StandardCharsets.UTF_8
                .newEncoder()
                .onMalformedInput(CodingErrorAction.REPLACE)
                .onUnmappableCharacter(CodingErrorAction.REPLACE);
        private final char[] chars = new char[CHUNK_LENGTH];
        private final CharBuffer in = CharBuffer.wrap(chars);
        /// View of [#buffer]
        private final ByteBuffer out = ByteBuffer.wrap(buffer);

        @Override
        public void encode(String string, int from, int to) {
            var next = from;
            while (next < to) {
                var count = Math.min(chars.length, to - next);
                if (next + count < to && Character.isHighSurrogate(string.charAt(next + count - 1))) {
                    count--; // Keep a surrogate pair in one chunk
                }
                string.getChars(next, next + count, chars, 0);
                in.clear().limit(count);
                while (in.hasRemaining()) {
                    out.clear().position(position);
                    encoder.encode(in, out, true);
                    position = out.position();
                    if (in.hasRemaining()) {
                        flush();
                    }
                }
                encoder.reset();
                next += count;
            }
        }
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[->" + outputStream + ']';
    }
}
