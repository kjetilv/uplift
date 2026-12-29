package com.github.kjetilv.uplift.json.rw.records;

import module java.base;

import com.github.kjetilv.uplift.json.io.ObjectWriter;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.rw.RecordWriter;
import com.github.kjetilv.uplift.json.rw.json.JsonFieldEvents;

abstract class AbstractRecordWriter<S, R extends Record, O> implements RecordWriter<S, R, O> {
    private final ObjectWriter<R> objectWriter;
    private final Supplier<O> builder;

    AbstractRecordWriter(ObjectWriter<R> objectWriter) {
        this(objectWriter, null);
    }

    AbstractRecordWriter(ObjectWriter<R> objectWriter, Supplier<O> builder) {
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
