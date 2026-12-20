package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.bytes.ByteBufferIntsBytesSource;

final class ByteBufferJsonIo extends AbstractJsonIo<ByteBuffer, ByteBuffer> {

    ByteBufferJsonIo() {
        this(null);
    }

    ByteBufferJsonIo(JsonSession jsonSession) {
        super(jsonSession);
    }

    @Override
    protected BytesSource bytesSource(ByteBuffer byteBuffer) {
        return new ByteBufferIntsBytesSource(byteBuffer);
    }
}
