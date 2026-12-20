package com.github.kjetilv.uplift.json.io;

import module java.base;

import com.github.kjetilv.uplift.json.BytesSource;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.bytes.ByteBufferIntsBytesSource;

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
