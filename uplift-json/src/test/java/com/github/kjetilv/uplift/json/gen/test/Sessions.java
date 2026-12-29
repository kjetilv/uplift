package com.github.kjetilv.uplift.json.gen.test;

import module java.base;

public final class Sessions {
    public static Session session(String source, Path tempDirectory) {
        return SessionsImpl.session(source, List.of(), List.of(), tempDirectory);
    }

    /// @param source Source with the record
    /// @param otherSources Sources of other types, each with a package and one public type
    /// @param options Compiler options
    /// @param tempDirectory Directory for sources and classes
    /// @return Session for the record
    public static Session session(String source, List<String> otherSources, List<String> options, Path tempDirectory) {
        return SessionsImpl.session(source, otherSources, options, tempDirectory);
    }

    private Sessions() {}
}
