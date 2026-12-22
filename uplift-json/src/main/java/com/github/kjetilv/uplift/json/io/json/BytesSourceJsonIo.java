package com.github.kjetilv.uplift.json.io.json;

import module java.base;

import com.github.kjetilv.uplift.json.BytesSource;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.Sink;

public final class BytesSourceJsonIo extends AbstractJsonIo<BytesSource, Sink> {

    public BytesSourceJsonIo() {
        this(null);
    }

    public BytesSourceJsonIo(JsonSession jsonSession) {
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
