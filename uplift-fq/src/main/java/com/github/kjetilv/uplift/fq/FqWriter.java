package com.github.kjetilv.uplift.fq;

import module java.base;

public interface FqWriter<T> extends AutoCloseable {

    default void write(T item) {
        write(List.of(item));
    }

    @Override
    void close();

    void write(List<T> item);
}
