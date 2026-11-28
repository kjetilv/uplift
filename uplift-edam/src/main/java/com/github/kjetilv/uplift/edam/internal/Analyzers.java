package com.github.kjetilv.uplift.edam.internal;

import module java.base;
import com.github.kjetilv.uplift.edam.patterns.Occurrence;
import com.github.kjetilv.uplift.hash.HashKind;

public final class Analyzers {

    public static <T, H extends HashKind<H>> Analyzer<T, H> analyzer(
        Hasher<T, H> hasher,
        Storage<Occurrence<H>, H> storage,
        InstantSource now,
        int maxLength
    ) {
        return new AnalyzerImpl<>(hasher, storage, now, maxLength);
    }

    private Analyzers() {

    }
}
