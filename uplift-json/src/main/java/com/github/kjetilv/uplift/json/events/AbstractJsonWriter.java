package com.github.kjetilv.uplift.json.events;

import module java.base;

import com.github.kjetilv.uplift.json.ObjectWriter;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.rw.JsonFieldEvents;
import com.github.kjetilv.uplift.json.rw.JsonWriter;

abstract class AbstractJsonWriter<S, R extends Record, O> implements JsonWriter<S, R, O> {
    private final ObjectWriter<R> objectWriter;
    private final Supplier<O> builder;

    AbstractJsonWriter(ObjectWriter<R> objectWriter) {
        this(objectWriter, null);
    }

    AbstractJsonWriter(ObjectWriter<R> objectWriter, Supplier<O> builder) {
        this.objectWriter = Objects.requireNonNull(objectWriter, "objectWriter");
        this.builder = builder;
    }

    @Override
    public final O write(R r) {
        if (builder == null) {
            throw new IllegalStateException(this + " requires an output");
        }
        var out = builder.get();
        write(r, out);
        return out;
    }

    @Override
    public final O write(R r, O out) {
        try (var output = output(out)) {
            write(r, output);
        }
        return out;
    }

    protected abstract Sink output(O out);

    private void write(R r, Sink sink) {
        objectWriter.write(r, new JsonFieldEvents(sink));
    }
}
