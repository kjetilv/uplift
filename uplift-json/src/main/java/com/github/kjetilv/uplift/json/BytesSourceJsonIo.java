package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.Sink;

final class BytesSourceJsonIo extends AbstractJsonIo<BytesSource, Sink> {

    BytesSourceJsonIo() {
        this(null);
    }

    BytesSourceJsonIo(JsonSession jsonSession) {
        super(jsonSession);
    }

    @Override
    protected Sink bytesSink(Sink sink) {
        return sink;
    }

    @Override
    protected BytesSource bytesSource(BytesSource bytesSource) {
        return bytesSource;
    }
}
