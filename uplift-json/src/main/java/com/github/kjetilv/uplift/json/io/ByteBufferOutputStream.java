package com.github.kjetilv.uplift.json.io;

import module java.base;

/// Puts bytes into a buffer, from its position. A put that does not fit throws [BufferOverflowException].
final class ByteBufferOutputStream extends OutputStream {
    private final ByteBuffer byteBuffer;

    ByteBufferOutputStream(ByteBuffer byteBuffer) {
        this.byteBuffer = Objects.requireNonNull(byteBuffer, "byteBuffer");
    }

    @Override
    public void write(int b) {
        byteBuffer.put((byte) b);
    }

    @Override
    public void write(byte[] bytes, int offset, int length) {
        byteBuffer.put(bytes, offset, length);
    }
}
