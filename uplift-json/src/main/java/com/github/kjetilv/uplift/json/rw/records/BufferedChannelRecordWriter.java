package com.github.kjetilv.uplift.json.rw.records;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.io.ObjectWriter;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.io.sink.BufferedByteChannelSink;

public final class BufferedChannelRecordWriter<R extends Record>
        extends AbstractRecordWriter<Void, R, WritableByteChannel> {
    private final Charset charset;
    private final int bufferSize;

    public BufferedChannelRecordWriter(ObjectWriter<R> objectWriter, Charset charset, int bufferSize) {
        super(objectWriter);
        this.charset = charset == null ? UTF_8 : charset;
        this.bufferSize = bufferSize > 0 ? bufferSize : DEFAULT_BUFFER_SIZE;
    }

    @Override
    protected Sink output(WritableByteChannel out) {
        return new BufferedByteChannelSink(out, charset, bufferSize);
    }

    private static final int DEFAULT_BUFFER_SIZE = 8192;
}
