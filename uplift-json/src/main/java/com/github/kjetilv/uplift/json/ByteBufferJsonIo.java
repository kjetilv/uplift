package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.bytes.ByteBufferIntsBytesSource;
import com.github.kjetilv.uplift.json.io.BytesSource;

public final class ByteBufferJsonIo extends AbstractJsonIo<ByteBuffer, ByteBuffer> {

    public ByteBufferJsonIo() {
        this(null);
    }

    public ByteBufferJsonIo(JsonSession jsonSession) {
        super(jsonSession);
    }

    @Override
    protected BytesSource bytesSource(ByteBuffer byteBuffer) {
        return new ByteBufferIntsBytesSource(byteBuffer);
    }
}
