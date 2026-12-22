package com.github.kjetilv.uplift.json.io.json;

import module java.base;

import com.github.kjetilv.uplift.json.BytesSource;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.Sink;
import com.github.kjetilv.uplift.json.Sinks;
import com.github.kjetilv.uplift.json.io.source.ByteArrayIntsBytesSource;

public final class ByteArrayJsonIo extends AbstractJsonIo<byte[], ByteArrayOutputStream> {

    private final Charset charset;

    public ByteArrayJsonIo() {
        this(null, null);
    }

    public ByteArrayJsonIo(JsonSession jsonSession) {
        this(jsonSession, null);
    }

    public ByteArrayJsonIo(JsonSession jsonSession, Charset charset) {
        super(jsonSession);
        this.charset = charset;
    }

    @Override
    protected Sink bytesSink(ByteArrayOutputStream out) {
        return Sinks.stream(out, charset);
    }

    @Override
    protected BytesSource bytesSource(byte[] bytes) {
        return new ByteArrayIntsBytesSource(bytes);
    }
}
