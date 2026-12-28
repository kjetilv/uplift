package com.github.kjetilv.uplift.json.io.sink;

import module java.base;

/// Writes to a channel through a buffer. The buffer is written when the next write does not fit, and on
/// [#close()]. A write larger than the buffer goes straight to the channel, after the buffer.
///
/// The buffer is on the heap, because the JDK encoder has a fast path for arrays.
public final class BufferedByteChannelSink extends AbstractBufferedSink {
    private final WritableByteChannel byteChannel;
    private final ByteBuffer buffer;
    private long length;
    /// Encodes long and quoted CSV cells. Created on the first CSV cell, and reused for all cells
    private Utf8Cells cells;

    public BufferedByteChannelSink(WritableByteChannel byteChannel, Charset charset, int bufferSize) {
        super(charset, bufferSize);
        this.byteChannel = Objects.requireNonNull(byteChannel, "byteChannel");
        this.buffer = ByteBuffer.allocate(bufferSize());
    }

    /// With UTF-8, writes shared bytes, without a string
    @Override
    public void accept(boolean bool) {
        if (utf8()) {
            write(bool ? TRUE : FALSE);
        } else {
            super.accept(bool);
        }
    }

    /// With UTF-8, writes the digits straight into the buffer, without a string
    @Override
    public void accept(long value) {
        if (!utf8() || value == Long.MIN_VALUE || buffer.capacity() < MAX_LONG_LENGTH) {
            super.accept(value);
            return;
        }
        ensure(MAX_LONG_LENGTH);
        var remaining = value;
        if (remaining < 0) {
            buffer.put((byte) '-');
            length++;
            remaining = -remaining;
        }
        var start = buffer.position();
        var end = start + digits(remaining);
        for (var i = end - 1; i >= start; i--) {
            buffer.put(i, (byte) ('0' + remaining % 10));
            remaining /= 10;
        }
        buffer.position(end);
        length += end - start;
    }

    /// With UTF-8, writes an ASCII char straight into the buffer, without a string
    @Override
    public void accept(char c) {
        if (utf8() && c < 0x80) {
            ensure(1);
            buffer.put((byte) c);
            length++;
        } else {
            super.accept(c);
        }
    }

    /// With UTF-8, encodes the cell straight into the buffer, without [String#getBytes(Charset)]. A short cell
    /// without quotes goes through [#accept(String)].
    @Override
    public void acceptCsv(String value, char separator) {
        if (!utf8() || value.isEmpty() || buffer.capacity() < MAX_SHORT_LENGTH) {
            super.acceptCsv(value, separator);
            return;
        }
        if (cells == null) {
            cells = new Utf8Cells(new CellOutput());
        }
        writeCsvCell(this, value, separator, cells);
    }

    @Override
    public void close() {
        flush();
    }

    /// @return Bytes accepted so far, written or buffered
    @Override
    public long length() {
        return length;
    }

    /// Writes a string of up to [#MAX_SHORT_LENGTH] ASCII chars straight into the buffer. For short strings, such as
    /// punctuation, map keys and small values, this is faster than [String#getBytes(Charset)].
    @Override
    boolean writeShortAscii(String string) {
        var count = string.length();
        if (count > MAX_SHORT_LENGTH || buffer.capacity() < MAX_SHORT_LENGTH) {
            return false;
        }
        ensure(count);
        var start = buffer.position();
        for (var i = 0; i < count; i++) {
            var c = string.charAt(i);
            if (c >= 0x80) {
                buffer.position(start);
                return false;
            }
            buffer.put((byte) c);
        }
        length += count;
        return true;
    }

    @Override
    void write(byte[] bytes) {
        length += bytes.length;
        if (bytes.length > buffer.remaining()) {
            flush();
        }
        if (bytes.length > buffer.capacity()) {
            write(ByteBuffer.wrap(bytes));
        } else {
            buffer.put(bytes);
        }
    }

    private void ensure(int count) {
        if (count > buffer.remaining()) {
            flush();
        }
    }

    private void flush() {
        buffer.flip();
        try {
            write(buffer);
        } finally {
            buffer.clear();
        }
    }

    private void write(ByteBuffer source) {
        try {
            while (source.hasRemaining()) {
                byteChannel.write(source);
            }
        } catch (Exception e) {
            throw new IllegalStateException(this + " failed to write", e);
        }
    }

    private static final byte[] TRUE = Canonical.TRUE.getBytes(StandardCharsets.UTF_8);
    private static final byte[] FALSE = Canonical.FALSE.getBytes(StandardCharsets.UTF_8);
    /// Longest string for [#writeShortAscii(String)]
    private static final int MAX_SHORT_LENGTH = 32;
    /// Sign and 19 digits
    private static final int MAX_LONG_LENGTH = 20;

    private static int digits(long value) {
        var digits = 1;
        for (var remaining = value; remaining >= 10; remaining /= 10) {
            digits++;
        }
        return digits;
    }

    private final class CellOutput implements Utf8Cells.Output {
        @Override
        public void encode(CharsetEncoder encoder, CharBuffer in) {
            var start = buffer.position();
            encoder.encode(in, buffer, true);
            length += buffer.position() - start;
        }

        @Override
        public void flush() {
            BufferedByteChannelSink.this.flush();
        }
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + length + "->" + byteChannel + "]";
    }
}
