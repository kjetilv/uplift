package com.github.kjetilv.uplift.json.rw.records;

import module java.base;

import com.github.kjetilv.uplift.json.BytesSource;
import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.Json;
import com.github.kjetilv.uplift.json.JsonIo;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.Sink;
import com.github.kjetilv.uplift.json.rw.RecordReader;

abstract class AbstractRecordReader<S, R extends Record> implements RecordReader<S, R> {
    private final Function<Consumer<R>, Callbacks> callbacksInitializer;
    private final JsonIo<BytesSource, Sink> instance;

    protected AbstractRecordReader(Function<Consumer<R>, Callbacks> callbacksInitializer, JsonSession jsonSession) {
        this.callbacksInitializer = Objects.requireNonNull(callbacksInitializer, "callbacks");
        this.instance = Json.Io.defaults(jsonSession);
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
