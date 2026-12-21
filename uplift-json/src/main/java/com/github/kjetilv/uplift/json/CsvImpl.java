package com.github.kjetilv.uplift.json;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.bytes.ByteInput;
import com.github.kjetilv.uplift.json.bytes.CsvTokens;
import com.github.kjetilv.uplift.json.callbacks.DefaultJsonSession;

/// Implements the value methods of [Csv] with the callbacks of a [JsonSession], as [Json] does.
///
/// The default session builds new, mutable lists and maps, so their lines are wrapped so that they cannot be changed.
/// Lines from another session are returned as the session gives them, as [Json] does, so that a session that shares
/// equal values between reads still gives the shared instances.
///
/// @param jsonSession Session that builds the values
/// @param immutable        True if lines are wrapped so that they cannot be changed
record CsvImpl(JsonSession jsonSession, boolean immutable) implements Csv {

    CsvImpl() {
        this(null);
    }

    CsvImpl(JsonSession jsonSession) {
        this(jsonSession == null ? new DefaultJsonSession() : jsonSession, jsonSession == null);
    }

    @Override
    public Callbacks parse(String source, Callbacks callbacks) {
        return parse(bytes(source), callbacks);
    }

    @Override
    public Callbacks parse(byte[] source, Callbacks callbacks) {
        return singleLine(CsvTokens.arrays(Objects.requireNonNull(source, "source")), callbacks);
    }

    @Override
    public Callbacks parse(InputStream source, Callbacks callbacks) {
        return singleLine(CsvTokens.arrays(ByteInput.of(source)), callbacks);
    }

    @Override
    public Callbacks parse(ByteBuffer source, Callbacks callbacks) {
        return singleLine(CsvTokens.arrays(ByteInput.of(source)), callbacks);
    }

    @Override
    public Callbacks parse(MemorySegment source, Callbacks callbacks) {
        return singleLine(CsvTokens.arrays(ByteInput.of(source)), callbacks);
    }

    @Override
    public Callbacks parse(Path source, Callbacks callbacks) {
        return read(source, input -> singleLine(CsvTokens.arrays(input), callbacks));
    }

    @Override
    public Callbacks parseMulti(String source, Callbacks callbacks) {
        return parseMulti(bytes(source), callbacks);
    }

    @Override
    public Callbacks parseMulti(byte[] source, Callbacks callbacks) {
        return all(CsvTokens.arrays(Objects.requireNonNull(source, "source")), callbacks);
    }

    @Override
    public Callbacks parseMulti(InputStream source, Callbacks callbacks) {
        return all(CsvTokens.arrays(ByteInput.of(source)), callbacks);
    }

    @Override
    public Callbacks parseMulti(ByteBuffer source, Callbacks callbacks) {
        return all(CsvTokens.arrays(ByteInput.of(source)), callbacks);
    }

    @Override
    public Callbacks parseMulti(MemorySegment source, Callbacks callbacks) {
        return all(CsvTokens.arrays(ByteInput.of(source)), callbacks);
    }

    @Override
    public Callbacks parseMulti(Path source, Callbacks callbacks) {
        return read(source, input -> all(CsvTokens.arrays(input), callbacks));
    }

    @Override
    public Callbacks parseRecords(String source, Callbacks callbacks) {
        return parseRecords(bytes(source), callbacks);
    }

    @Override
    public Callbacks parseRecords(byte[] source, Callbacks callbacks) {
        return all(CsvTokens.of(Objects.requireNonNull(source, "source"), callbacks), callbacks);
    }

    @Override
    public Callbacks parseRecords(InputStream source, Callbacks callbacks) {
        return all(CsvTokens.of(ByteInput.of(source), callbacks), callbacks);
    }

    @Override
    public Callbacks parseRecords(ByteBuffer source, Callbacks callbacks) {
        return all(CsvTokens.of(ByteInput.of(source), callbacks), callbacks);
    }

    @Override
    public Callbacks parseRecords(MemorySegment source, Callbacks callbacks) {
        return all(CsvTokens.of(ByteInput.of(source), callbacks), callbacks);
    }

    @Override
    public Callbacks parseRecords(Path source, Callbacks callbacks) {
        return read(source, input -> all(CsvTokens.of(input, callbacks), callbacks));
    }

    @Override
    public List<Object> list(String source) {
        return first(collect(callbacks -> parse(source, callbacks)));
    }

    @Override
    public List<Object> list(byte[] source) {
        return first(collect(callbacks -> parse(source, callbacks)));
    }

    @Override
    public List<Object> list(InputStream source) {
        return first(collect(callbacks -> parse(source, callbacks)));
    }

    @Override
    public List<Object> list(ByteBuffer source) {
        return first(collect(callbacks -> parse(source, callbacks)));
    }

    @Override
    public List<Object> list(MemorySegment source) {
        return first(collect(callbacks -> parse(source, callbacks)));
    }

    @Override
    public List<Object> list(Path source) {
        return first(collect(callbacks -> parse(source, callbacks)));
    }

    @Override
    public List<List<Object>> lists(String source) {
        return collect(callbacks -> parseMulti(source, callbacks));
    }

    @Override
    public List<List<Object>> lists(byte[] source) {
        return collect(callbacks -> parseMulti(source, callbacks));
    }

    @Override
    public List<List<Object>> lists(InputStream source) {
        return collect(callbacks -> parseMulti(source, callbacks));
    }

    @Override
    public List<List<Object>> lists(ByteBuffer source) {
        return collect(callbacks -> parseMulti(source, callbacks));
    }

    @Override
    public List<List<Object>> lists(MemorySegment source) {
        return collect(callbacks -> parseMulti(source, callbacks));
    }

    @Override
    public List<List<Object>> lists(Path source) {
        return collect(callbacks -> parseMulti(source, callbacks));
    }

    @Override
    public List<Map<String, Object>> maps(String source) {
        return collect(callbacks -> parseRecords(source, callbacks));
    }

    @Override
    public List<Map<String, Object>> maps(byte[] source) {
        return collect(callbacks -> parseRecords(source, callbacks));
    }

    @Override
    public List<Map<String, Object>> maps(InputStream source) {
        return collect(callbacks -> parseRecords(source, callbacks));
    }

    @Override
    public List<Map<String, Object>> maps(ByteBuffer source) {
        return collect(callbacks -> parseRecords(source, callbacks));
    }

    @Override
    public List<Map<String, Object>> maps(MemorySegment source) {
        return collect(callbacks -> parseRecords(source, callbacks));
    }

    @Override
    public List<Map<String, Object>> maps(Path source) {
        return collect(callbacks -> parseRecords(source, callbacks));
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
