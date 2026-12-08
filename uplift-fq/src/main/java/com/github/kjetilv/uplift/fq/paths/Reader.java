package com.github.kjetilv.uplift.fq.paths;

public interface Reader<I> {
    void close();

    I read();
}
