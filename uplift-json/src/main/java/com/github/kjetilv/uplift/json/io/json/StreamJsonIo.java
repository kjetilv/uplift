package com.github.kjetilv.uplift.json.io.json;

import module java.base;

import com.github.kjetilv.uplift.json.BytesSource;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.Sink;
import com.github.kjetilv.uplift.json.Sinks;
import com.github.kjetilv.uplift.json.io.source.InputStreamIntsBytesSource;

public final class StreamJsonIo extends AbstractJsonIo<InputStream, OutputStream> {

    public StreamJsonIo() {
        this(null);
    }

    public StreamJsonIo(JsonSession jsonSession) {
        super(jsonSession);
    }

    @Override
    protected Sink bytesSink(OutputStream outputStream) {
        return Sinks.stream(outputStream);
    }

    @Override
    protected BytesSource bytesSource(InputStream inputStream) {
        return new InputStreamIntsBytesSource(inputStream);
    }
}
