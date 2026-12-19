package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.Sink;

public final class BytesSourceJsonIo extends AbstractJsonIo<BytesSource, Sink> {

    public BytesSourceJsonIo() {
        this(null);
    }

    public BytesSourceJsonIo(JsonSession jsonSession) {
        super(jsonSession);
    }

    @Override
    protected BytesSource bytesSource(BytesSource bytesSource) {
        return bytesSource;
    }

    @Override
    protected Sink bytesSink(Sink sink) {
        return sink;
    }
}
