package com.github.kjetilv.uplift.json.io;

import module java.base;

import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.Sink;

public final class ByteChannelJsonIo extends AbstractJsonIo<ReadableByteChannel, WritableByteChannel> {
    private final Charset encoding;

    public ByteChannelJsonIo() {
        this(null, null);
    }

    public ByteChannelJsonIo(JsonSession jsonSession, Charset encoding) {
        super(jsonSession);
        this.encoding = encoding;
    }

    @Override
    protected Sink bytesSink(WritableByteChannel channel) {
        return Sink.channel(channel, encoding);
    }
}
