package com.github.kjetilv.uplift.json.io.json;

import module java.base;

import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.io.Sinks;
import com.github.kjetilv.uplift.json.io.source.ByteArrayIntsBytesSource;

public final class ByteArrayJsonIo extends AbstractJsonIo<byte[], ByteArrayOutputStream> {

    private final Charset charset;

    public ByteArrayJsonIo() {
        this(null, null);
    }

    public ByteArrayJsonIo(ReadSession readSession) {
        this(readSession, null);
    }

    public ByteArrayJsonIo(ReadSession readSession, Charset charset) {
        super(readSession);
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
