package com.github.kjetilv.uplift.json.io;

import module java.base;

import com.github.kjetilv.uplift.json.BytesSource;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.bytes.ByteArrayIntsBytesSource;

public final class ByteArrayJsonIo extends AbstractJsonIo<byte[], byte[]> {
    public ByteArrayJsonIo() {
        this(null);
    }

    public ByteArrayJsonIo(JsonSession jsonSession) {
        super(jsonSession);
    }

    @Override
    protected BytesSource bytesSource(byte[] bytes) {
        return new ByteArrayIntsBytesSource(bytes);
    }
}
