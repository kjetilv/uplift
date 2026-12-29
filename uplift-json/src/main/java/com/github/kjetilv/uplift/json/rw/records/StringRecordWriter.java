package com.github.kjetilv.uplift.json.rw.records;

import com.github.kjetilv.uplift.json.io.ObjectWriter;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.io.Sinks;

public final class StringRecordWriter<R extends Record> extends AbstractRecordWriter<String, R, StringBuilder> {
    public StringRecordWriter(ObjectWriter<R> objectWriter) {
        super(objectWriter, () -> new StringBuilder(INITIAL_CAPACITY));
    }

    @Override
    protected Sink output(StringBuilder out) {
        return Sinks.string(out);
    }

    /// Start size of the output. The default of 16 chars makes a typical document grow the builder many
    /// times, and each growth copies all output so far.
    private static final int INITIAL_CAPACITY = 1024;
}
