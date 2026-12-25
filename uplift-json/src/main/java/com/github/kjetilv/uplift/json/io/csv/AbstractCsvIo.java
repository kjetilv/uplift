package com.github.kjetilv.uplift.json.io.csv;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.CsvIo;
import com.github.kjetilv.uplift.json.DefaultPullParser;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.PullParser;
import com.github.kjetilv.uplift.json.ReadException;
import com.github.kjetilv.uplift.json.Sink;
import com.github.kjetilv.uplift.json.Tokens;
import com.github.kjetilv.uplift.json.io.source.ByteInput;

/// Implements [CsvIo] for all input and output types. A subclass gives its input to the parse as a [CsvSource], with
/// [#read(Object, Function)], and its output to the write as a [Sink], with [#sink(Object, ToLongFunction)]. The rows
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

    private final JsonSession jsonSession;

    private final CsvFormat format;

    /// True if lines are wrapped so that they cannot be changed
    private final boolean immutable;

    /// @param jsonSession Session, or null for the default session
    /// @param format      Format, or null for [CsvFormat#DEFAULT]
    AbstractCsvIo(JsonSession jsonSession, CsvFormat format) {
        this.jsonSession = jsonSession == null ? JsonSession.defaultSession() : jsonSession;
        this.immutable = jsonSession == null;
        this.format = format;
    }

    @Override
    public List<Object> list(I in) {
        return first(collect(callbacks -> parse(in, callbacks)));
    }

    @Override
    public List<List<Object>> lists(I in) {
        return collect(callbacks -> parseMulti(in, callbacks));
    }

    @Override
    public List<Map<String, Object>> maps(I in) {
        return collect(callbacks -> parseRecords(in, callbacks));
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

    /// Gives the input to the parse. Closes what it opens, such as a file.
    ///
    /// @param in    Input
    /// @param parse Parse of the CSV
    /// @return Result of the parse
    protected abstract <T> T read(I in, Function<CsvSource, T> parse);

    /// Gives a sink for the output to the write, in UTF-8. Closes the sink, which flushes it, and closes what it
    /// opens, such as a file.
    ///
    /// @param out   Output
    /// @param write Write of the CSV
    /// @return Result of the write
    protected abstract long sink(O out, ToLongFunction<Sink> write);

    /// Collects the lines that a parse gives to the session's callbacks
    @SuppressWarnings("unchecked")
    private <T> List<T> collect(Consumer<Callbacks> parse) {
        var results = new ArrayList<T>();
        parse.accept(jsonSession.callbacks(value -> results.add((T) line(value))));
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

    /// Parses each line, and calls [Callbacks#line()] between lines. Unlike
    /// [com.github.kjetilv.uplift.json.JsonIo#parseMulti(Object, Callbacks)], it does not call [Callbacks#line()]
    /// after the last line, and gives back the callbacks if there are no lines.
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
    protected sealed interface CsvSource {

        /// @param format Format, or null for the default
        /// @return Tokens for plain values, with no header row
        Tokens arrays(CsvFormat format);

        /// @param callbacks Callbacks, to resolve the header
        /// @param format    Format, or null for the default
        /// @return Tokens for a header row and records
        Tokens records(Callbacks callbacks, CsvFormat format);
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

    /// @param input Streaming input
    protected record InputCsvSource(ByteInput input) implements CsvSource {

        public InputCsvSource {
            Objects.requireNonNull(input, "input");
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
