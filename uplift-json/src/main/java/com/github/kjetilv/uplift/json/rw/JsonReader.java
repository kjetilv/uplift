package com.github.kjetilv.uplift.json.rw;

import module java.base;

public interface JsonReader<S, R extends Record> {
    R read(S source);

    void read(S source, Consumer<R> set);
}
