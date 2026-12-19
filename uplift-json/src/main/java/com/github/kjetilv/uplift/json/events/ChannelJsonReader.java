package com.github.kjetilv.uplift.json.events;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.bytes.ChannelIntSource;
import com.github.kjetilv.uplift.json.io.BytesSource;

public final class ChannelJsonReader<R extends Record> extends AbstractJsonReader<ReadableByteChannel, R> {
    private final long length;

    public ChannelJsonReader(Function<Consumer<R>, Callbacks> callbacksInitializer, long length) {
        this(callbacksInitializer, null, length);
    }

    public ChannelJsonReader(
            Function<Consumer<R>, Callbacks> callbacksInitializer, JsonSession jsonSession, long length) {
        super(callbacksInitializer, jsonSession);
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
