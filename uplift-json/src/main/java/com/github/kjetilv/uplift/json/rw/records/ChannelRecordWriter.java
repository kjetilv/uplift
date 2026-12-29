package com.github.kjetilv.uplift.json.rw.records;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.io.ObjectWriter;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.io.sink.ByteChannelSink;

public final class ChannelRecordWriter<R extends Record> extends AbstractRecordWriter<Void, R, WritableByteChannel> {
    private final Charset charset;

    public ChannelRecordWriter(ObjectWriter<R> objectWriter, Charset charset) {
        super(objectWriter);
        this.charset = charset == null ? UTF_8 : charset;
    }

    @Override
    protected Sink output(WritableByteChannel out) {
        return new ByteChannelSink(out, charset);
    }
}
