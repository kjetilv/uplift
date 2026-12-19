package com.github.kjetilv.uplift.json;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

@SuppressWarnings({"unused", "UnusedReturnValue"})
public interface Json {
    Json INSTANCE = new JsonImpl();

    static Json instance(JsonSession jsonSession) {
        return jsonSession == null ? INSTANCE : new JsonImpl(jsonSession);
    }

    default String write(Object object) {
        try (var baos = new ByteArrayOutputStream()) {
            write(object, baos);
            return baos.toString(UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to write " + object, e);
        }
    }

    void write(Object object, OutputStream outputStream);

    /// Parses one value from the tokens. Tokens after the value are not read.
    Callbacks parse(Tokens tokens, Callbacks callbacks);
}
