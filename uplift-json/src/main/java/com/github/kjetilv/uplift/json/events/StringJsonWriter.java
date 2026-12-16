package com.github.kjetilv.uplift.json.events;

import com.github.kjetilv.uplift.json.ObjectWriter;
import com.github.kjetilv.uplift.json.io.Sink;

public final class StringJsonWriter<T extends Record> extends AbstractJsonWriter<String, T, StringBuilder> {

    public StringJsonWriter(ObjectWriter<T> objectWriter) {
        super(objectWriter, () -> new StringBuilder(INITIAL_CAPACITY));
    }

    @Override
    protected Sink output(StringBuilder out) {
        return Sink.string(out);
    }

    /// Start size of the output. The default of 16 chars makes a typical document grow the builder many
    /// times, and each growth copies all output so far.
    private static final int INITIAL_CAPACITY = 1024;
}
