package com.github.kjetilv.uplift.json.io.json;

import module java.base;

import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.io.Sinks;
import com.github.kjetilv.uplift.json.io.source.InputStreamIntsBytesSource;

public final class StreamJsonIo extends AbstractJsonIo<InputStream, OutputStream> {

    public StreamJsonIo() {
        this(null);
    }

    public StreamJsonIo(ReadSession readSession) {
        super(readSession);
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
