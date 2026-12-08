package com.github.kjetilv.uplift.fq.paths;

public interface Tombstone<S> {
    boolean isSet();

    boolean isTombstone(S value);

    void set(String inscription);
}
