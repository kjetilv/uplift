package com.github.kjetilv.uplift.json.events;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.bytes.InputStreamIntsBytesSource;
import com.github.kjetilv.uplift.json.io.BytesSource;

public final class InputStreamJsonReader<R extends Record> extends AbstractJsonReader<InputStream, R> {
    public InputStreamJsonReader(Function<Consumer<R>, Callbacks> callbacksInitializer) {
        this(callbacksInitializer, null);
    }

    public InputStreamJsonReader(Function<Consumer<R>, Callbacks> callbacksInitializer, JsonSession jsonSession) {
        super(callbacksInitializer, jsonSession);
    }

    @Override
    protected BytesSource input(InputStream source) {
        return new InputStreamIntsBytesSource(source);
    }
}
