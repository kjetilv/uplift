package com.github.kjetilv.uplift.fq.flows;

public interface Name {
    static Name of(String name) {
        return new NameImpl(name);
    }

    default boolean isBlank() {
        return name().isBlank();
    }

    String name();
}
