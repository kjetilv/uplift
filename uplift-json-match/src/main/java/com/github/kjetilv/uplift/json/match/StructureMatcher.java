package com.github.kjetilv.uplift.json.match;

@FunctionalInterface
public interface StructureMatcher<T> {
    default boolean contains(T part) {
        return match(part).matches();
    }

    Match<T> match(T part);
}
