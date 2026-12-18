package com.github.kjetilv.uplift.json.events;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.Json;
import com.github.kjetilv.uplift.json.JsonReader;
import com.github.kjetilv.uplift.json.Tokens;
import com.github.kjetilv.uplift.json.bytes.ByteInput;
import com.github.kjetilv.uplift.json.bytes.CsvTokens;

/// Reads CSV with a header row, see [CsvTokens]. Each data row gets new callbacks, and so a new builder.
///
/// @param <S> Type of source
/// @param <T> Type of record
public final class CsvRecordReader<S, T extends Record> implements JsonReader<S, T> {
    /// Copies the whole string to UTF-8 bytes before it reads. See also [#ofStringChunked(Function)].
    ///
    /// @param callbacks Callbacks
    /// @param <T>       Type of record
    public static <T extends Record> CsvRecordReader<String, T> ofString(Function<Consumer<T>, Callbacks> callbacks) {
        return new CsvRecordReader<>(callbacks, direct((source, cb) -> CsvTokens.of(source.getBytes(UTF_8), cb)));
    }

    /// Encodes the string to UTF-8 one window at a time, with [ByteInput#of(String)], so the whole document is
    /// never copied. This allocates less than [#ofString(Function)] for a long string, but it is slower: about 6%
    /// in `CsvReadBenchmark` with ASCII data and long cells.
    ///
    /// @param callbacks Callbacks
    /// @param <T>       Type of record
    public static <T extends Record> CsvRecordReader<String, T> ofStringChunked(
            Function<Consumer<T>, Callbacks> callbacks) {
        return new CsvRecordReader<>(callbacks, direct((source, cb) -> CsvTokens.of(ByteInput.of(source), cb)));
    }

    public static <T extends Record> CsvRecordReader<byte[], T> ofBytes(Function<Consumer<T>, Callbacks> callbacks) {
        return new CsvRecordReader<>(callbacks, direct(CsvTokens::of));
    }

    /// @param callbacks Callbacks
    /// @param <T>       Type of record
    /// @return Reader for a stream. The reader does not close the stream
    public static <T extends Record> CsvRecordReader<InputStream, T> ofStream(
            Function<Consumer<T>, Callbacks> callbacks) {
        return new CsvRecordReader<>(callbacks, direct((source, cb) -> CsvTokens.of(ByteInput.of(source), cb)));
    }

    /// @param callbacks Callbacks
    /// @param length    Number of bytes to read. The reader never reads past this
    /// @param <T>       Type of record
    /// @return Reader for a channel. The reader does not close the channel
    public static <T extends Record> CsvRecordReader<ReadableByteChannel, T> ofChannel(
            Function<Consumer<T>, Callbacks> callbacks, long length) {
        if (length < 0) {
            throw new IllegalArgumentException("length must be >= 0: " + length);
        }
        return new CsvRecordReader<>(callbacks, direct((source, cb) -> CsvTokens.of(ByteInput.of(source, length), cb)));
    }

    /// @param callbacks Callbacks
    /// @param <T>       Type of record
    /// @return Reader for a file. The reader opens and closes the file
    public static <T extends Record> CsvRecordReader<Path, T> ofFile(Function<Consumer<T>, Callbacks> callbacks) {
        return new CsvRecordReader<>(callbacks, (path, cb, rows) -> {
            try (var channel = Files.newByteChannel(path)) {
                rows.accept(CsvTokens.of(ByteInput.of(channel, channel.size()), cb));
            } catch (IOException e) {
                throw new UncheckedIOException("Failed to read " + path, e);
            }
        });
    }

    // LAZY STREAMS
    //
    // The header row is read when the stream is created. Each data row is read when the stream asks for the next
    // record, so a short-circuiting operation such as `limit` stops reading. A row that is not valid throws
    // ReadException from the stream operation that reads it.

    /// Lazy stream of the records in a file. The stream holds the file open. Close the stream, for example with
    /// try-with-resources, to close the file.
    ///
    /// @param callbacks Callbacks
    /// @param path      File
    /// @param <T>       Type of record
    /// @return Stream of records, one per data row
    /// @throws UncheckedIOException If the file cannot be opened
    public static <T extends Record> Stream<T> stream(Function<Consumer<T>, Callbacks> callbacks, Path path) {
        Objects.requireNonNull(callbacks, "callbacks");
        SeekableByteChannel channel;
        try {
            channel = Files.newByteChannel(path);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to open " + path, e);
        }
        try {
            return stream(callbacks, ByteInput.of(channel, channel.size())).onClose(() -> close(channel, path));
        } catch (IOException e) {
            throw closing(channel, path, new UncheckedIOException("Failed to read size of " + path, e));
        } catch (RuntimeException e) {
            throw closing(channel, path, e);
        }
    }

    /// Lazy stream of the records in an input stream. Closing the returned stream does not close the input
    /// stream.
    ///
    /// @param callbacks Callbacks
    /// @param source    Input stream
    /// @param <T>       Type of record
    /// @return Stream of records, one per data row
    public static <T extends Record> Stream<T> stream(Function<Consumer<T>, Callbacks> callbacks, InputStream source) {
        return stream(callbacks, ByteInput.of(source));
    }

    /// Lazy stream of the records in the next `length` bytes of a channel. Closing the returned stream does not
    /// close the channel.
    ///
    /// @param callbacks Callbacks
    /// @param source    Channel
    /// @param length    Number of bytes to read. The stream never reads past this
    /// @param <T>       Type of record
    /// @return Stream of records, one per data row
    public static <T extends Record> Stream<T> stream(
            Function<Consumer<T>, Callbacks> callbacks, ReadableByteChannel source, long length) {
        return stream(callbacks, ByteInput.of(source, length));
    }

    /// Lazy stream of the records in a byte array. The array is scanned in place, so do not change it while the
    /// stream is in use.
    ///
    /// @param callbacks Callbacks
    /// @param source    UTF-8 bytes
    /// @param <T>       Type of record
    /// @return Stream of records, one per data row
    public static <T extends Record> Stream<T> stream(Function<Consumer<T>, Callbacks> callbacks, byte[] source) {
        Objects.requireNonNull(callbacks, "callbacks");
        return rows(CsvTokens.of(source, callbacks.apply(_ -> {})), callbacks);
    }

    private final Function<Consumer<T>, Callbacks> callbacksInitializer;
    private final Opener<S> opener;

    private CsvRecordReader(Function<Consumer<T>, Callbacks> callbacksInitializer, Opener<S> opener) {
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

    private static <T extends Record> Stream<T> stream(Function<Consumer<T>, Callbacks> callbacks, ByteInput input) {
        Objects.requireNonNull(callbacks, "callbacks");
        return rows(CsvTokens.of(input, callbacks.apply(_ -> {})), callbacks);
    }

    private static <T extends Record> Stream<T> rows(Tokens tokens, Function<Consumer<T>, Callbacks> callbacks) {
        return StreamSupport.stream(new Rows<>(tokens, callbacks), false);
    }

    /// Closes the channel after a failure
    ///
    /// @return The failure, with any failure to close added as suppressed
    private static RuntimeException closing(Channel channel, Path path, RuntimeException failure) {
        try {
            close(channel, path);
        } catch (RuntimeException e) {
            failure.addSuppressed(e);
        }
        return failure;
    }

    private static void close(Channel channel, Path path) {
        try {
            channel.close();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to close " + path, e);
        }
    }

    private static <S> Opener<S> direct(BiFunction<S, Callbacks, Tokens> tokens) {
        return (source, callbacks, rows) -> rows.accept(tokens.apply(source, callbacks));
    }

    /// Reads one data row for each [#tryAdvance(Consumer)]. Each row gets new callbacks, and so a new builder.
    private static final class Rows<T extends Record> extends Spliterators.AbstractSpliterator<T> {
        private final Tokens tokens;
        private final Function<Consumer<T>, Callbacks> callbacks;

        private Rows(Tokens tokens, Function<Consumer<T>, Callbacks> callbacks) {
            super(Long.MAX_VALUE, ORDERED | NONNULL);
            this.tokens = tokens;
            this.callbacks = callbacks;
        }

        @Override
        public boolean tryAdvance(Consumer<? super T> action) {
            if (tokens.done()) {
                return false;
            }
            Json.instance().parse(tokens, callbacks.apply(action::accept));
            return true;
        }
    }

    /// Opens a source, and gives its tokens to the row loop. Closes what it opened.
    @FunctionalInterface
    private interface Opener<S> {
        /// @param source    Source
        /// @param callbacks Callbacks, to resolve the header
        /// @param rows      Row loop
        void open(S source, Callbacks callbacks, Consumer<Tokens> rows);
    }
}
