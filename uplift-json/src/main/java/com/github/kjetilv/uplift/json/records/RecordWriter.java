package com.github.kjetilv.uplift.json.records;

@FunctionalInterface
public interface RecordWriter<S, R extends Record, O> {
    default O write(R r) {
        throw new IllegalStateException(this + " does not support returned values");
    }

    O write(R r, O out);
}
