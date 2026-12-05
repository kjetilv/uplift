package com.github.kjetilv.uplift.lambda;

import java.net.URI;
import java.util.function.Consumer;

@SuppressWarnings("unused")
public interface LamdbdaManaged extends Consumer<String>, AutoCloseable {

    @Override
    default void accept(String name) {
        try (var looper = looper(name)) {
            looper.run();
        }
    }

    @Override
    void close();

    URI lambdaUri();

    LambdaLooper looper(String name);
}
