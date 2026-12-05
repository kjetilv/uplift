package com.github.kjetilv.uplift.lambda;

import module java.base;

@FunctionalInterface
public interface InvocationSource extends AutoCloseable {

    @Override
    default void close() {
    }

    Optional<CompletableFuture<Invocation>> next();
}
