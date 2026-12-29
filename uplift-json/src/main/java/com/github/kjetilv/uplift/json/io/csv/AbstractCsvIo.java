package com.github.kjetilv.uplift.json.io.csv;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.CsvIo;
import com.github.kjetilv.uplift.json.ReadException;
import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.io.common.ValuesSpliterator;
import com.github.kjetilv.uplift.json.io.pull.DefaultPullParser;
import com.github.kjetilv.uplift.json.io.pull.PullParser;
import com.github.kjetilv.uplift.json.io.pull.Tokens;
import com.github.kjetilv.uplift.json.io.source.ByteInput;

/// Implements [CsvIo] for all input and output types. A subclass gives its input to the parse as a [CsvSource], with
/// [#source(Object)], and its output to the write as a [Sink], with [#sink(Object, ToLongFunction)]. The rows
/// are written by [CsvRows].
///
/// The default session builds new, mutable lists and maps, so their lines are wrapped so that they cannot be changed.
/// Lines from another session are returned as the session gives them, so that a session that shares equal values
/// between reads still gives the shared instances.
public abstract sealed class AbstractCsvIo<I, O> implements CsvIo<I, O>
        permits ByteArrayCsvIo,
                ByteBufferCsvIo,
                ByteChannelCsvIo,
                CharCsvIo,
                MemorySegmentCsvIo,
                PathCsvIo,
                StreamCsvIo,
                StringCsvIo {

    private final ReadSession readSession;

    private final CsvFormat format;

    /// True if lines are wrapped so that they cannot be changed
    private final boolean immutable;

    /// @param readSession Session, or null for the default session
    /// @param format      Format, or null for [CsvFormat#DEFAULT]
    AbstractCsvIo(ReadSession readSession, CsvFormat format) {
        this.readSession = readSession == null ? ReadSession.createDefault() : readSession;
        this.immutable = readSession == null;
        this.format = format;
    }

    @Override
    public List<Object> list(I in) {
        return first(collect(callbacks -> parse(in, callbacks)));
    }

    @Override
    public Stream<List<Object>> lists(I in) {
        return stream(in, (source, _) -> source.arrays(format));
    }

    @Override
    public Stream<Map<String, Object>> maps(I in) {
        return stream(in, (source, callbacks) -> source.records(callbacks, format));
    }

    @Override
    public Callbacks parse(I in, Callbacks callbacks) {
        return read(in, source -> singleLine(source.arrays(format), callbacks));
    }

    @Override
    public Callbacks parseMulti(I in, Callbacks callbacks) {
        return read(in, source -> all(source.arrays(format), callbacks));
    }

    @Override
    public Callbacks parseRecords(I in, Callbacks callbacks) {
        return read(in, source -> all(source.records(callbacks, format), callbacks));
    }

    @Override
    public long write(Object object, O out) {
        return sink(out, sink -> {
            var start = sink.length();
            CsvRows.write(object, sink, format);
            return sink.length() - start;
        });
    }

    /// @param in Input
    /// @return Source, which closes what this method opens, such as a file
    protected abstract CsvSource source(I in);

    /// Gives a sink for the output to the write, in UTF-8. Closes the sink, which flushes it, and closes what it
    /// opens, such as a file.
    ///
    /// @param out   Output
    /// @param write Write of the CSV
    /// @return Result of the write
    protected abstract long sink(O out, ToLongFunction<Sink> write);

    /// Gives the input to the parse, and closes the source after it
    private <T> T read(I in, Function<CsvSource, T> parse) {
        try (var source = source(in)) {
            return parse.apply(source);
        }
    }

    /// Lazy stream of the lines that the session builds. Closing the stream closes the source.
    ///
    /// @param in        Input
    /// @param tokenizer Gives the tokens of the lines. The callbacks are used only to resolve a header
    @SuppressWarnings("unchecked")
    private <T> Stream<T> stream(I in, BiFunction<CsvSource, Callbacks, Tokens> tokenizer) {
        Function<Consumer<T>, Callbacks> callbacks =
                onDone -> readSession.callbacks(value -> onDone.accept((T) line(value)));
        var source = source(in);
        try {
            var tokens = tokenizer.apply(source, callbacks.apply(_ -> {}));
            return ValuesSpliterator.stream(tokens, callbacks).onClose(source::close);
        } catch (RuntimeException e) {
            try {
                source.close();
            } catch (RuntimeException closeFailure) {
                e.addSuppressed(closeFailure);
            }
            throw e;
        }
    }

    /// Collects the lines that a parse gives to the session's callbacks
    @SuppressWarnings("unchecked")
    private <T> List<T> collect(Consumer<Callbacks> parse) {
        var results = new ArrayList<T>();
        parse.accept(readSession.callbacks(value -> results.add((T) line(value))));
        return Collections.unmodifiableList(results);
    }

    private Object line(Object value) {
        return switch (value) {
            case List<?> list -> immutable ? Collections.unmodifiableList(list) : list;
            case Map<?, ?> map -> immutable ? Collections.unmodifiableMap(map) : map;
            case null, default -> throw new IllegalStateException("Not a line: " + value);
        };
    }

    private static final PullParser PULL_PARSER = new DefaultPullParser();

    private static List<Object> first(List<List<Object>> lines) {
        return lines.isEmpty() ? List.of() : lines.getFirst();
    }

    /// Parses the only line, if there is one
    ///
    /// @return The callbacks after the line, or the given callbacks if there is no line
    /// @throws ReadException If there is more than one line
    private static Callbacks singleLine(Tokens tokens, Callbacks callbacks) {
        if (tokens.done()) {
            return callbacks;
        }
        var walker = PULL_PARSER.pull(tokens, callbacks);
        if (!tokens.done()) {
            throw new ReadException("More than one line", null, tokens.position());
        }
        return walker;
    }

    /// Parses each line, and calls [Callbacks#line()] between lines, but not after the last line. Gives back the
    /// callbacks if there are no lines.
    private static Callbacks all(Tokens tokens, Callbacks callbacks) {
        var walker = callbacks;
        while (!tokens.done()) {
            walker = PULL_PARSER.pull(tokens, walker);
            if (!tokens.done()) {
                walker = walker.line();
            }
        }
        return walker;
    }

    /// CSV input, as a byte array or as a stream of bytes. A byte array is read with a faster lexer.
    protected sealed interface CsvSource extends AutoCloseable {

        /// @param format Format, or null for the default
        /// @return Tokens for plain values, with no header row
        Tokens arrays(CsvFormat format);

        /// @param callbacks Callbacks, to resolve the header
        /// @param format    Format, or null for the default
        /// @return Tokens for a header row and records
        Tokens records(Callbacks callbacks, CsvFormat format);

        /// Closes what was opened to read the input. Does not close an input that the caller gave.
        @Override
        default void close() {}
    }

    /// @param bytes CSV document
    protected record BytesCsvSource(byte[] bytes) implements CsvSource {

        public BytesCsvSource {
            Objects.requireNonNull(bytes, "bytes");
        }

        @Override
        public Tokens arrays(CsvFormat format) {
            return CsvTokens.arrays(bytes, format);
        }

        @Override
        public Tokens records(Callbacks callbacks, CsvFormat format) {
            return CsvTokens.of(bytes, callbacks, format);
        }
    }

    /// @param input  Streaming input
    /// @param closer Closes what was opened to read the input
    protected record InputCsvSource(ByteInput input, Runnable closer) implements CsvSource {

        public InputCsvSource {
            Objects.requireNonNull(input, "input");
            Objects.requireNonNull(closer, "closer");
        }

        public InputCsvSource(ByteInput input) {
            this(input, () -> {});
        }

        @Override
        public void close() {
            closer.run();
        }

        @Override
        public Tokens arrays(CsvFormat format) {
            return CsvTokens.arrays(input, format);
        }

        @Override
        public Tokens records(Callbacks callbacks, CsvFormat format) {
            return CsvTokens.of(input, callbacks, format);
        }
    }
}
