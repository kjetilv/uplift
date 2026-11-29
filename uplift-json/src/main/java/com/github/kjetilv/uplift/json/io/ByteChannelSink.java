package com.github.kjetilv.uplift.json.io;

import module java.base;

public final class ByteChannelSink extends AbstractEncodingSink {

    private final WritableByteChannel byteChannel;

    private final LongAdder bytesWritten = new LongAdder();

    public ByteChannelSink(WritableByteChannel byteChannel, Charset charset) {
        super(charset);
        this.byteChannel = byteChannel;
    }

    @Override
    public void accept(String string) {
        write(string.getBytes(charset()));
    }

    /// Writes field names from a [shared cache][EncodedFields] when the charset is UTF-8
    @Override
    public void acceptField(String field) {
        if (utf8()) {
            write(EncodedFields.UTF_8_BYTES.get(field));
        } else {
            super.acceptField(field);
        }
    }

    /// @param bytes Bytes. They may be shared, and are only read.
    private void write(byte[] bytes) {
        try {
            byteChannel.write(ByteBuffer.wrap(bytes));
            bytesWritten.add(bytes.length);
        } catch (Exception e) {
            throw new RuntimeException(this + " failed to write " + bytes.length + " bytes", e);
        }
    }

    @Override
    public Mark mark() {
        var l = bytesWritten.longValue();
        return () -> l != bytesWritten.longValue();
    }

    @Override
    public long length() {
        return bytesWritten.longValue();
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + bytesWritten + "->" + byteChannel + "]";
    }
}
