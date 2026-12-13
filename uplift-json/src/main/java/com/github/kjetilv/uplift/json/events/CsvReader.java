package com.github.kjetilv.uplift.json.events;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.Json;
import com.github.kjetilv.uplift.json.JsonReader;
import com.github.kjetilv.uplift.json.bytes.ByteInput;
import com.github.kjetilv.uplift.json.bytes.CsvTokens;

/// Reads CSV with a header row, see [CsvTokens]. Each data row gets new callbacks, and so a new builder.
///
/// @param <S> Type of source
/// @param <T> Type of record
public final class CsvReader<S, T extends Record> implements JsonReader<S, T> {

    public static <T extends Record> CsvReader<String, T> ofString(Function<Consumer<T>, Callbacks> callbacks) {
        return new CsvReader<>(callbacks, direct((source, cb) -> new CsvTokens(source.getBytes(UTF_8), cb)));
    }

    public static <T extends Record> CsvReader<byte[], T> ofBytes(Function<Consumer<T>, Callbacks> callbacks) {
        return new CsvReader<>(callbacks, direct(CsvTokens::new));
    }

    /// @param callbacks Callbacks
    /// @param <T>       Type of record
    /// @return Reader for a stream. The reader does not close the stream
    public static <T extends Record> CsvReader<InputStream, T> ofStream(Function<Consumer<T>, Callbacks> callbacks) {
        return new CsvReader<>(callbacks, direct((source, cb) -> new CsvTokens(ByteInput.of(source), cb)));
    }

    /// @param callbacks Callbacks
    /// @param length    Number of bytes to read. The reader never reads past this
    /// @param <T>       Type of record
    /// @return Reader for a channel. The reader does not close the channel
    public static <T extends Record> CsvReader<ReadableByteChannel, T> ofChannel(
            Function<Consumer<T>, Callbacks> callbacks, long length) {
        if (length < 0) {
            throw new IllegalArgumentException("length must be >= 0: " + length);
        }
        return new CsvReader<>(callbacks, direct((source, cb) -> new CsvTokens(ByteInput.of(source, length), cb)));
    }

    /// @param callbacks Callbacks
    /// @param <T>       Type of record
    /// @return Reader for a file. The reader opens and closes the file
    public static <T extends Record> CsvReader<Path, T> ofFile(Function<Consumer<T>, Callbacks> callbacks) {
        return new CsvReader<>(callbacks, (path, cb, rows) -> {
            try (var channel = Files.newByteChannel(path)) {
                rows.accept(new CsvTokens(ByteInput.of(channel, channel.size()), cb));
            } catch (IOException e) {
                throw new UncheckedIOException("Failed to read " + path, e);
            }
        });
    }

    private final Function<Consumer<T>, Callbacks> callbacksInitializer;

    private final Opener<S> opener;

    private CsvReader(Function<Consumer<T>, Callbacks> callbacksInitializer, Opener<S> opener) {
        this.callbacksInitializer = Objects.requireNonNull(callbacksInitializer, "callbacksInitializer");
        this.opener = Objects.requireNonNull(opener, "opener");
    }

    /// @return The record of the only data row, or null if there are no data rows
    /// @throws IllegalStateException If there is more than one data row. Use [#read(Object, Consumer)]
    @Override
    public T read(S source) {
        var reference = new AtomicReference<T>();
        read(source, row -> {
            if (reference.getAndSet(row) != null) {
                throw new IllegalStateException("More than one row, use read(source, consumer)");
            }
        });
        return reference.get();
    }

    @Override
    public void read(S source, Consumer<T> set) {
        opener.open(source, callbacksInitializer.apply(set), tokens -> {
            while (!tokens.done()) {
                Json.instance().parse(tokens, callbacksInitializer.apply(set));
            }
        });
    }

    private static <S> Opener<S> direct(BiFunction<S, Callbacks, CsvTokens> tokens) {
        return (source, callbacks, rows) -> rows.accept(tokens.apply(source, callbacks));
    }

    /// Opens a source, and gives its tokens to the row loop. Closes what it opened.
    @FunctionalInterface
    private interface Opener<S> {

        /// @param source    Source
        /// @param callbacks Callbacks, to resolve the header
        /// @param rows      Row loop
        void open(S source, Callbacks callbacks, Consumer<CsvTokens> rows);
    }
}
