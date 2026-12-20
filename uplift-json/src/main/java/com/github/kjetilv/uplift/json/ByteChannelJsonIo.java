package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.Sink;

final class ByteChannelJsonIo extends AbstractJsonIo<ReadableByteChannel, WritableByteChannel> {
    private final Charset encoding;

    ByteChannelJsonIo() {
        this(null, null);
    }

    ByteChannelJsonIo(JsonSession jsonSession, Charset encoding) {
        super(jsonSession);
        this.encoding = encoding;
    }

    @Override
    protected Sink bytesSink(WritableByteChannel channel) {
        return Sink.channel(channel, encoding);
    }

    @Override
    protected BytesSource bytesSource(ReadableByteChannel channel) {
        return unsupported();
    }
}
