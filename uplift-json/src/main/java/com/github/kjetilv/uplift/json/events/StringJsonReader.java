package com.github.kjetilv.uplift.json.events;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.bytes.ByteArrayIntsBytesSource;
import com.github.kjetilv.uplift.json.io.BytesSource;

public final class StringJsonReader<R extends Record> extends AbstractJsonReader<String, R> {
    public StringJsonReader(Function<Consumer<R>, Callbacks> callbacksInitializer) {
        this(callbacksInitializer, null);
    }

    public StringJsonReader(Function<Consumer<R>, Callbacks> callbacksInitializer, JsonSession jsonSession) {
        super(callbacksInitializer, jsonSession);
    }

    @Override
    protected BytesSource input(String source) {
        return new ByteArrayIntsBytesSource(source.getBytes(UTF_8));
    }
}
