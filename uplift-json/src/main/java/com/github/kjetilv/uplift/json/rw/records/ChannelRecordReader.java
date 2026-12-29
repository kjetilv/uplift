package com.github.kjetilv.uplift.json.rw.records;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.source.ChannelIntSource;

public final class ChannelRecordReader<R extends Record> extends AbstractRecordReader<ReadableByteChannel, R> {
    private final long length;

    public ChannelRecordReader(Function<Consumer<R>, Callbacks> callbacksInitializer, long length) {
        this(callbacksInitializer, null, length);
    }

    public ChannelRecordReader(
            Function<Consumer<R>, Callbacks> callbacksInitializer, ReadSession readSession, long length) {
        super(callbacksInitializer, readSession);
        if (length < 0) {
            throw new IllegalArgumentException("len must be >= 0: " + length);
        }
        this.length = length;
    }

    @Override
    protected BytesSource input(ReadableByteChannel source) {
        return new ChannelIntSource(source, length);
    }
}
