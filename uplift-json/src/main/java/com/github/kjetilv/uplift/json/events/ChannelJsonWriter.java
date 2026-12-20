package com.github.kjetilv.uplift.json.events;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.ObjectWriter;
import com.github.kjetilv.uplift.json.Sink;
import com.github.kjetilv.uplift.json.io.ByteChannelSink;

public final class ChannelJsonWriter<R extends Record> extends AbstractJsonWriter<Void, R, WritableByteChannel> {
    private final Charset charset;

    public ChannelJsonWriter(ObjectWriter<R> objectWriter, Charset charset) {
        super(objectWriter);
        this.charset = charset == null ? UTF_8 : charset;
    }

    @Override
    protected Sink output(WritableByteChannel out) {
        return new ByteChannelSink(out, charset);
    }
}
