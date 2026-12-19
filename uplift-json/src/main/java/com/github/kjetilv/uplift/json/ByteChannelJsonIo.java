package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.Sink;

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
    protected BytesSource bytesSource(ReadableByteChannel channel) {
        return unsupported();
    }

    @Override
    protected Sink bytesSink(WritableByteChannel channel) {
        return Sink.channel(channel, encoding);
    }
}
