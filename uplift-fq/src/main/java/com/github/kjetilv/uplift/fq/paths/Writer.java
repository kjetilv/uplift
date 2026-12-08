package com.github.kjetilv.uplift.fq.paths;

public interface Writer<I> {
    void close();

    Writer<I> write(I line);
}
