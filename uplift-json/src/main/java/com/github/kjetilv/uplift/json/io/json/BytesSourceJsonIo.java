package com.github.kjetilv.uplift.json.io.json;

import module java.base;

import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.Sink;

public final class BytesSourceJsonIo extends AbstractJsonIo<BytesSource, Sink> {

    public BytesSourceJsonIo() {
        this(null);
    }

    public BytesSourceJsonIo(ReadSession readSession) {
        super(readSession);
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
