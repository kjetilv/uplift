package com.github.kjetilv.uplift.json.io.sink;

import module java.base;

/// Writes to a channel without a buffer. Each write continues until the channel has accepted all the bytes.
public final class ByteChannelSink extends AbstractEncodingSink {
    private final WritableByteChannel byteChannel;
    private final LongAdder bytesWritten = new LongAdder();

    public ByteChannelSink(WritableByteChannel byteChannel, Charset charset) {
        super(charset);
        this.byteChannel = byteChannel;
    }

    @Override
    public Mark mark() {
        var l = bytesWritten.longValue();
        return () -> l != bytesWritten.longValue();
    }

    /// Writes field names from a [shared cache][EncodedFields] when the charset is UTF-8
    @Override
    public void acceptField(String field) {
        if (isUtf8()) {
            write(EncodedFields.UTF_8_BYTES.get(field));
        } else {
            super.acceptField(field);
        }
    }

    @Override
    public void accept(String string) {
        write(string.getBytes(charset()));
    }

    @Override
    public long length() {
        return bytesWritten.longValue();
    }

    /// @param bytes Bytes. They may be shared, and are only read.
    private void write(byte[] bytes) {
        try {
            var source = ByteBuffer.wrap(bytes);
            while (source.hasRemaining()) {
                byteChannel.write(source);
            }
            bytesWritten.add(bytes.length);
        } catch (Exception e) {
            throw new RuntimeException(this + " failed to write " + bytes.length + " bytes", e);
        }
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + bytesWritten + "->" + byteChannel + "]";
    }
}
