package com.github.kjetilv.uplift.json.events;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.bytes.ByteArrayIntsBytesSource;
import com.github.kjetilv.uplift.json.io.BytesSource;

public final class BytesJsonReader<R extends Record> extends AbstractJsonReader<byte[], R> {
    public BytesJsonReader(Function<Consumer<R>, Callbacks> callbacksInitializer) {
        this(callbacksInitializer, null);
    }

    public BytesJsonReader(Function<Consumer<R>, Callbacks> callbacksInitializer, JsonSession jsonSession) {
        super(callbacksInitializer, jsonSession);
    }

    @Override
    protected BytesSource input(byte[] source) {
        return new ByteArrayIntsBytesSource(source);
    }
}
