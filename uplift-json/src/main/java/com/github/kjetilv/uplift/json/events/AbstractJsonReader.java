package com.github.kjetilv.uplift.json.events;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.JsonIo;
import com.github.kjetilv.uplift.json.JsonIos;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.rw.JsonReader;

abstract class AbstractJsonReader<S, R extends Record> implements JsonReader<S, R> {
    private final Function<Consumer<R>, Callbacks> callbacksInitializer;
    private final JsonIo<BytesSource, Sink> instance;

    protected AbstractJsonReader(Function<Consumer<R>, Callbacks> callbacksInitializer, JsonSession jsonSession) {
        this.callbacksInitializer = Objects.requireNonNull(callbacksInitializer, "callbacks");
        this.instance = JsonIos.defaults(jsonSession);
    }

    @Override
    public final R read(S source) {
        var reference = new AtomicReference<R>();
        read(source, reference::set);
        return reference.get();
    }

    @Override
    public final void read(S source, Consumer<R> setter) {
        instance.parse(input(source), callbacksInitializer.apply(setter));
    }

    protected abstract BytesSource input(S source);
}
