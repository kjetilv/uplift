package com.github.kjetilv.uplift.json.io;

import module java.base;

import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.Sink;

public final class ByteChannelJsonIo extends AbstractJsonIo<ReadableByteChannel, WritableByteChannel> {
    private final Charset charset;

    public ByteChannelJsonIo() {
        this(null, null);
    }

    public ByteChannelJsonIo(JsonSession jsonSession, Charset charset) {
        super(jsonSession);
        this.charset = charset;
    }

    @Override
    protected Sink bytesSink(WritableByteChannel channel) {
        return Sink.channel(channel, charset);
    }
}
