package com.github.kjetilv.uplift.json.rw;

@FunctionalInterface
public interface JsonWriter<S, R extends Record, O> {
    default O write(R r) {
        throw new IllegalStateException(this + " does not support returned values");
    }

    O write(R r, O out);
}
