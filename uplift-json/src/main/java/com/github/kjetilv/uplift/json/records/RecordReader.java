package com.github.kjetilv.uplift.json.records;

import module java.base;

public interface RecordReader<S, R extends Record> {
    R read(S source);

    void read(S source, Consumer<R> set);
}
