package com.github.kjetilv.uplift.json.io;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.CsvIo;
import com.github.kjetilv.uplift.json.DefaultPullParser;
import com.github.kjetilv.uplift.json.JsonIo;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.ReadException;
import com.github.kjetilv.uplift.json.Tokens;
import com.github.kjetilv.uplift.json.bytes.ByteInput;
import com.github.kjetilv.uplift.json.bytes.CsvTokens;

public class StringCsvIo implements CsvIo<String, StringBuilder> {
    private final JsonSession jsonSession;

    private final boolean immutable;

    public StringCsvIo(JsonSession jsonSession) {
        this(jsonSession, false);
    }

    public StringCsvIo(boolean immutable) {
        this(null, immutable);
    }

    public StringCsvIo(JsonSession jsonSession, boolean immutable) {
        this.jsonSession = jsonSession;
        this.immutable = immutable;
    }

    @Override
    public List<Object> list(String source) {
        return first(collect(callbacks -> parse(source, callbacks)));
    }

    @Override
    public List<List<Object>> lists(String source) {
        return collect(callbacks -> parseMulti(source, callbacks));
    }

    @Override
    public List<Map<String, Object>> maps(String source) {
        return collect(callbacks -> parseRecords(source, callbacks));
    }

    @Override
    public Callbacks parse(String source, Callbacks callbacks) {
        return doParse(bytes(source), callbacks);
    }

    @Override
    public Callbacks parseRecords(String source, Callbacks callbacks) {
        return doParseRecords(bytes(source), callbacks);
    }

    @Override
    public Callbacks parseMulti(String source, Callbacks callbacks) {
        return doParseMulti(bytes(source), callbacks);
    }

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

    private static final DefaultPullParser PULL_PARSER = new DefaultPullParser();

    private static Callbacks doParseRecords(byte[] bytes, Callbacks callbacks) {
        return all(CsvTokens.of(Objects.requireNonNull(bytes, "source"), callbacks), callbacks);
    }

    private static Callbacks doParseMulti(byte[] bytes, Callbacks callbacks) {
        return all(CsvTokens.arrays(Objects.requireNonNull(bytes, "bytes")), callbacks);
    }

    private static Callbacks doParse(byte[] bytes, Callbacks callbacks) {
        return singleLine(CsvTokens.arrays(Objects.requireNonNull(bytes, "bytes")), callbacks);
    }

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
        var walker = parse(tokens, callbacks);
        if (!tokens.done()) {
            throw new ReadException("More than one line", null, tokens.position());
        }
        return walker;
    }

    private static Callbacks parse(Tokens tokens, Callbacks callbacks) {
        return PULL_PARSER.pull(tokens, callbacks);
    }

    /// Parses each line, and calls [Callbacks#line()] between lines, as [JsonIo#parseMulti(Object, Callbacks)] does
    private static Callbacks all(Tokens tokens, Callbacks callbacks) {
        var walker = callbacks;
        while (!tokens.done()) {
            walker = parse(tokens, walker);
            if (!tokens.done()) {
                walker = walker.line();
            }
        }
        return walker;
    }

    private static byte[] bytes(String source) {
        return Objects.requireNonNull(source, "source").getBytes(UTF_8);
    }

    private static <T> T read(Path path, Function<ByteInput, T> reader) {
        try (var channel = FileChannel.open(Objects.requireNonNull(path, "path"), StandardOpenOption.READ)) {
            return reader.apply(ByteInput.of(channel, channel.size()));
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read " + path, e);
        }
    }
}
