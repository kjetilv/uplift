package com.github.kjetilv.uplift.json.rw.records;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.io.csv.CsvTokens;
import com.github.kjetilv.uplift.json.io.pull.DefaultPullParser;
import com.github.kjetilv.uplift.json.io.pull.PullParser;
import com.github.kjetilv.uplift.json.io.pull.Tokens;
import com.github.kjetilv.uplift.json.io.source.ByteInput;
import com.github.kjetilv.uplift.json.rw.RecordReader;

/// Reads CSV with a header row, see [CsvTokens]. Each data row gets new callbacks, and so a new builder.
///
/// @param <S> Type of source
/// @param <R> Type of record
public final class CsvRecordReader<S, R extends Record> implements RecordReader<S, R> {

    /// Copies the whole string to UTF-8 bytes before it reads. See also [#ofStringChunked(Function, CsvFormat)].
    ///
    /// @param callbacks Callbacks
    /// @param format    Format, or null for [CsvFormat#DEFAULT]
    /// @param <R>       Type of record
    public static <R extends Record> CsvRecordReader<String, R> ofString(
            Function<Consumer<R>, Callbacks> callbacks, CsvFormat format) {
        return new CsvRecordReader<>(
                callbacks, format, direct((source, cb, f) -> CsvTokens.of(source.getBytes(UTF_8), cb, f)));
    }

    /// Encodes the string to UTF-8 one window at a time, with [ByteInput#of(String)], so the whole document is
    /// never copied. This allocates less than [#ofString(Function, CsvFormat)] for a long string, but it is slower:
    /// about 6%
    /// in `CsvReadBenchmark` with ASCII data and long cells.
    ///
    /// @param callbacks Callbacks
    /// @param format    Format, or null for [CsvFormat#DEFAULT]
    /// @param <R>       Type of record
    public static <R extends Record> CsvRecordReader<String, R> ofStringChunked(
            Function<Consumer<R>, Callbacks> callbacks, CsvFormat format) {
        return new CsvRecordReader<>(
                callbacks, format, direct((source, cb, f) -> CsvTokens.of(ByteInput.of(source), cb, f)));
    }

    public static <R extends Record> CsvRecordReader<byte[], R> ofBytes(
            Function<Consumer<R>, Callbacks> callbacks, CsvFormat format) {
        return new CsvRecordReader<>(callbacks, format, direct(CsvTokens::of));
    }

    /// @param callbacks Callbacks
    /// @param format    Format, or null for [CsvFormat#DEFAULT]
    /// @param <R>       Type of record
    /// @return Reader for a stream. The reader does not close the stream
    public static <R extends Record> CsvRecordReader<InputStream, R> ofStream(
            Function<Consumer<R>, Callbacks> callbacks, CsvFormat format) {
        return new CsvRecordReader<>(
                callbacks, format, direct((source, cb, f) -> CsvTokens.of(ByteInput.of(source), cb, f)));
    }

    /// @param callbacks Callbacks
    /// @param length    Number of bytes to read. The reader never reads past this
    /// @param format    Format, or null for [CsvFormat#DEFAULT]
    /// @param <R>       Type of record
    /// @return Reader for a channel. The reader does not close the channel
    public static <R extends Record> CsvRecordReader<ReadableByteChannel, R> ofChannel(
            Function<Consumer<R>, Callbacks> callbacks, long length, CsvFormat format) {
        if (length < 0) {
            throw new IllegalArgumentException("length must be >= 0: " + length);
        }
        return new CsvRecordReader<>(
                callbacks, format, direct((source, cb, f) -> CsvTokens.of(ByteInput.of(source, length), cb, f)));
    }

    /// @param callbacks Callbacks
    /// @param format    Format, or null for [CsvFormat#DEFAULT]
    /// @param <R>       Type of record
    /// @return Reader for a file. The reader opens and closes the file
    public static <R extends Record> CsvRecordReader<Path, R> ofFile(
            Function<Consumer<R>, Callbacks> callbacks, CsvFormat format) {
        return new CsvRecordReader<>(callbacks, format, (path, cb, f, rows) -> {
            try (var channel = Files.newByteChannel(path)) {
                rows.accept(CsvTokens.of(ByteInput.of(channel, channel.size()), cb, f));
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
    /// @param format    Format, or null for [CsvFormat#DEFAULT]
    /// @param <R>       Type of record
    /// @return Stream of records, one per data row
    /// @throws UncheckedIOException If the file cannot be opened
    public static <R extends Record> Stream<R> stream(
            Function<Consumer<R>, Callbacks> callbacks, Path path, CsvFormat format) {
        Objects.requireNonNull(callbacks, "callbacks");
        SeekableByteChannel channel;
        try {
            channel = Files.newByteChannel(path);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to open " + path, e);
        }
        try {
            return stream(callbacks, ByteInput.of(channel, channel.size()), format)
                    .onClose(() -> close(channel, path));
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
    /// @param format    Format, or null for [CsvFormat#DEFAULT]
    /// @param <R>       Type of record
    /// @return Stream of records, one per data row
    public static <R extends Record> Stream<R> stream(
            Function<Consumer<R>, Callbacks> callbacks, InputStream source, CsvFormat format) {
        return stream(callbacks, ByteInput.of(source), format);
    }

    /// Lazy stream of the records in the next `length` bytes of a channel. Closing the returned stream does not
    /// close the channel.
    ///
    /// @param callbacks Callbacks
    /// @param source    Channel
    /// @param length    Number of bytes to read. The stream never reads past this
    /// @param format    Format, or null for [CsvFormat#DEFAULT]
    /// @param <R>       Type of record
    /// @return Stream of records, one per data row
    public static <R extends Record> Stream<R> stream(
            Function<Consumer<R>, Callbacks> callbacks, ReadableByteChannel source, long length, CsvFormat format) {
        return stream(callbacks, ByteInput.of(source, length), format);
    }

    /// Lazy stream of the records in a byte array. The array is scanned in place, so do not change it while the
    /// stream is in use.
    ///
    /// @param callbacks Callbacks
    /// @param source    UTF-8 bytes
    /// @param format    Format, or null for [CsvFormat#DEFAULT]
    /// @param <R>       Type of record
    /// @return Stream of records, one per data row
    public static <R extends Record> Stream<R> stream(
            Function<Consumer<R>, Callbacks> callbacks, byte[] source, CsvFormat format) {
        Objects.requireNonNull(callbacks, "callbacks");
        return rows(CsvTokens.of(source, callbacks.apply(_ -> {}), format), callbacks);
    }

    /// Parses one value from the tokens. Tokens after the value are not read.
    public static Callbacks parse(Tokens tokens, Callbacks callbacks) {
        return PULL_PARSER.pull(tokens, callbacks);
    }

    private final Function<Consumer<R>, Callbacks> callbacksInitializer;
    private final CsvFormat format;
    private final Opener<S> opener;

    private CsvRecordReader(Function<Consumer<R>, Callbacks> callbacksInitializer, CsvFormat format, Opener<S> opener) {
        this.callbacksInitializer = Objects.requireNonNull(callbacksInitializer, "callbacksInitializer");
        this.format = format;
        this.opener = Objects.requireNonNull(opener, "opener");
    }

    /// @return The record of the only data row, or null if there are no data rows
    /// @throws IllegalStateException If there is more than one data row. Use [#read(Object, Consumer)]
    @Override
    public R read(S source) {
        var reference = new AtomicReference<R>();
        read(source, row -> {
            if (reference.getAndSet(row) != null) {
                throw new IllegalStateException("More than one row, use read(source, consumer)");
            }
        });
        return reference.get();
    }

    @Override
    public void read(S source, Consumer<R> set) {
        opener.open(source, callbacksInitializer.apply(set), format, tokens -> {
            while (!tokens.done()) {
                parse(tokens, callbacksInitializer.apply(set));
            }
        });
    }

    private static final PullParser PULL_PARSER = new DefaultPullParser();

    private static <R extends Record> Stream<R> stream(
            Function<Consumer<R>, Callbacks> callbacks, ByteInput input, CsvFormat format) {
        Objects.requireNonNull(callbacks, "callbacks");
        return rows(CsvTokens.of(input, callbacks.apply(_ -> {}), format), callbacks);
    }

    private static <R extends Record> Stream<R> rows(Tokens tokens, Function<Consumer<R>, Callbacks> callbacks) {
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

    private static <S> Opener<S> direct(Tokenizer<S> tokenizer) {
        return (source, callbacks, format, rows) -> rows.accept(tokenizer.tokens(source, callbacks, format));
    }

    /// Reads one data row for each [#tryAdvance(Consumer)]. Each row gets new callbacks, and so a new builder.
    private static final class Rows<R extends Record> extends Spliterators.AbstractSpliterator<R> {
        private final Tokens tokens;
        private final Function<Consumer<R>, Callbacks> callbacks;

        private Rows(Tokens tokens, Function<Consumer<R>, Callbacks> callbacks) {
            super(Long.MAX_VALUE, ORDERED | NONNULL);
            this.tokens = tokens;
            this.callbacks = callbacks;
        }

        @Override
        public boolean tryAdvance(Consumer<? super R> action) {
            if (tokens.done()) {
                return false;
            }
            parse(tokens, callbacks.apply(action::accept));
            return true;
        }
    }

    /// Opens a source, and gives its tokens to the row loop. Closes what it opened.
    @FunctionalInterface
    private interface Opener<S> {
        /// @param source    Source
        /// @param callbacks Callbacks, to resolve the header
        /// @param format    Format, or null for [CsvFormat#DEFAULT]
        /// @param rows      Row loop
        void open(S source, Callbacks callbacks, CsvFormat format, Consumer<Tokens> rows);
    }

    /// Gives the tokens of a source that it does not open or close
    @FunctionalInterface
    private interface Tokenizer<S> {
        Tokens tokens(S source, Callbacks callbacks, CsvFormat format);
    }
}
