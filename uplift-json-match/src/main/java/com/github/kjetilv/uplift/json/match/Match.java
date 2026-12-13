package com.github.kjetilv.uplift.json.match;

import module java.base;

public sealed interface Match<T> {

    default Stream<Probe<T>> leaves() {
        return pathways().stream().flatMap(Probe::leaves);
    }

    List<? extends Probe<T>> pathways();

    boolean matches();

    record Paths<T>(List<? extends Probe<T>> pathways) implements Match<T> {

        @Override
        public boolean matches() {
            return pathways().stream().allMatch(Probe::found);
        }
    }
}
