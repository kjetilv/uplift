package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.bytes.ByteArrayIntsBytesSource;

final class ByteArrayJsonIo extends AbstractJsonIo<byte[], byte[]> {
    ByteArrayJsonIo() {
        this(null);
    }

    ByteArrayJsonIo(JsonSession jsonSession) {
        super(jsonSession);
    }

    @Override
    protected BytesSource bytesSource(byte[] bytes) {
        return new ByteArrayIntsBytesSource(bytes);
    }
}
