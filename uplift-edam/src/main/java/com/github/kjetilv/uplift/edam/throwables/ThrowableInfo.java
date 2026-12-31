package com.github.kjetilv.uplift.edam.throwables;

import module java.base;

import com.github.kjetilv.uplift.edam.Info;
import com.github.kjetilv.uplift.edam.patterns.Occurrence;
import com.github.kjetilv.uplift.hash.Hash;
import com.github.kjetilv.uplift.hash.HashKind;

public record ThrowableInfo<H extends HashKind<H>>(
        Throwable source, Occurrence<H> occurrence, List<String> full, List<String> brief, List<String> messages)
        implements Info<Throwable, H> {
    public ThrowableInfo {
        Objects.requireNonNull(occurrence, "occurrence");
    }

    @Override
    public Hash<H> hash() {
        return occurrence.hash();
    }

    public int volume() {
        return full.stream().mapToInt(String::length).sum();
    }

    public int lines() {
        return full.size();
    }

    public String causeChain() {
        return messages().stream().collect(Collectors.joining(SEP, PREFIX, SUFFIX));
    }

    private static final String SEP = " <- ";
    private static final String PREFIX = "[";
    private static final String SUFFIX = "]";

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + occurrence
                + ": " + full.size()
                + " chars, " + messages.size()
                + " messages]";
    }
}
