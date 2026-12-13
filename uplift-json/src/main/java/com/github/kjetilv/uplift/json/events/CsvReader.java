package com.github.kjetilv.uplift.json.events;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.Json;
import com.github.kjetilv.uplift.json.JsonReader;
import com.github.kjetilv.uplift.json.bytes.CsvTokens;

/// Reads CSV with a header row, see [CsvTokens]. Each data row gets new callbacks, and so a new builder.
public final class CsvReader<T extends Record> implements JsonReader<String, T> {

    private final Function<Consumer<T>, Callbacks> callbacksInitializer;

    public CsvReader(Function<Consumer<T>, Callbacks> callbacksInitializer) {
        this.callbacksInitializer = Objects.requireNonNull(callbacksInitializer, "callbacksInitializer");
    }

    /// @return The record of the only data row, or null if there are no data rows
    /// @throws IllegalStateException If there is more than one data row. Use [#read(String, Consumer)]
    @Override
    public T read(String source) {
        var reference = new AtomicReference<T>();
        read(source, row -> {
            if (reference.getAndSet(row) != null) {
                throw new IllegalStateException("More than one row, use read(source, consumer)");
            }
        });
        return reference.get();
    }

    @Override
    public void read(String source, Consumer<T> set) {
        var tokens = new CsvTokens(source.getBytes(UTF_8), callbacksInitializer.apply(set));
        while (!tokens.done()) {
            Json.instance().parse(tokens, callbacksInitializer.apply(set));
        }
    }
}
