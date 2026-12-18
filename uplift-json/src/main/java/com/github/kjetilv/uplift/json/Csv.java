package com.github.kjetilv.uplift.json;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.bytes.ByteInput;
import com.github.kjetilv.uplift.json.bytes.CsvTokens;
import com.github.kjetilv.uplift.json.callbacks.ValueCallbacks;
import com.github.kjetilv.uplift.json.io.ReadException;

/// Reads CSV with the [CsvTokens] token stream and the same [Callbacks] as [Json].
///
/// - `parse` gives one line to the callbacks, as a JSON array. It fails if there is more than one line
/// - `parseMulti` gives each line to the callbacks as a JSON array, and calls [Callbacks#line()] between lines
/// - `parseRecords` reads a header line, then gives each following line to the callbacks as a JSON object, and calls
///   [Callbacks#line()] between lines. As in [Json], the [TokenResolver] of the callbacks decides the value types: with
///   a resolver, columns get the types of the fields they resolve to, and unknown columns are skipped. Without one,
///   every column is a field, see [CsvTokens]
///
/// `list`, `lists` and `maps` use these methods to read plain values:
///
/// - `list` reads one line into a list of values
/// - `lists` reads all lines into a list of values for each line
/// - `maps` reads a header line, and gives each following line as a map from column name to value
///
/// All methods read the whole source before they return. They do not close a source given to them. A [Path] is
/// opened and closed by the method. The lists and maps returned by `list`, `lists` and `maps` cannot be changed. They
/// can contain nulls.
@SuppressWarnings("UnusedReturnValue")
public interface Csv {

    Csv INSTANCE = new Csv() {};

    static Csv instance() {
        return INSTANCE;
    }

    default Callbacks parse(String source, Callbacks callbacks) {
        return parse(bytes(source), callbacks);
    }

    default Callbacks parse(byte[] source, Callbacks callbacks) {
        return one(CsvTokens.arrays(Objects.requireNonNull(source, "source")), callbacks);
    }

    default Callbacks parse(InputStream source, Callbacks callbacks) {
        return one(CsvTokens.arrays(ByteInput.of(source)), callbacks);
    }

    default Callbacks parse(ByteBuffer source, Callbacks callbacks) {
        return one(CsvTokens.arrays(ByteInput.of(source)), callbacks);
    }

    default Callbacks parse(MemorySegment source, Callbacks callbacks) {
        return one(CsvTokens.arrays(ByteInput.of(source)), callbacks);
    }

    default Callbacks parse(Path source, Callbacks callbacks) {
        return read(source, input -> one(CsvTokens.arrays(input), callbacks));
    }

    default Callbacks parseMulti(String source, Callbacks callbacks) {
        return parseMulti(bytes(source), callbacks);
    }

    default Callbacks parseMulti(byte[] source, Callbacks callbacks) {
        return all(CsvTokens.arrays(Objects.requireNonNull(source, "source")), callbacks);
    }

    default Callbacks parseMulti(InputStream source, Callbacks callbacks) {
        return all(CsvTokens.arrays(ByteInput.of(source)), callbacks);
    }

    default Callbacks parseMulti(ByteBuffer source, Callbacks callbacks) {
        return all(CsvTokens.arrays(ByteInput.of(source)), callbacks);
    }

    default Callbacks parseMulti(MemorySegment source, Callbacks callbacks) {
        return all(CsvTokens.arrays(ByteInput.of(source)), callbacks);
    }

    default Callbacks parseMulti(Path source, Callbacks callbacks) {
        return read(source, input -> all(CsvTokens.arrays(input), callbacks));
    }

    default Callbacks parseRecords(String source, Callbacks callbacks) {
        return parseRecords(bytes(source), callbacks);
    }

    default Callbacks parseRecords(byte[] source, Callbacks callbacks) {
        return all(CsvTokens.of(Objects.requireNonNull(source, "source"), callbacks), callbacks);
    }

    default Callbacks parseRecords(InputStream source, Callbacks callbacks) {
        return all(CsvTokens.of(ByteInput.of(source), callbacks), callbacks);
    }

    default Callbacks parseRecords(ByteBuffer source, Callbacks callbacks) {
        return all(CsvTokens.of(ByteInput.of(source), callbacks), callbacks);
    }

    default Callbacks parseRecords(MemorySegment source, Callbacks callbacks) {
        return all(CsvTokens.of(ByteInput.of(source), callbacks), callbacks);
    }

    default Callbacks parseRecords(Path source, Callbacks callbacks) {
        return read(source, input -> all(CsvTokens.of(input, callbacks), callbacks));
    }

    default List<Object> list(String source) {
        return first(collect(callbacks -> parse(source, callbacks)));
    }

    default List<Object> list(byte[] source) {
        return first(collect(callbacks -> parse(source, callbacks)));
    }

    default List<Object> list(InputStream source) {
        return first(collect(callbacks -> parse(source, callbacks)));
    }

    default List<Object> list(ByteBuffer source) {
        return first(collect(callbacks -> parse(source, callbacks)));
    }

    default List<Object> list(MemorySegment source) {
        return first(collect(callbacks -> parse(source, callbacks)));
    }

    default List<Object> list(Path source) {
        return first(collect(callbacks -> parse(source, callbacks)));
    }

    default List<List<Object>> lists(String source) {
        return collect(callbacks -> parseMulti(source, callbacks));
    }

    default List<List<Object>> lists(byte[] source) {
        return collect(callbacks -> parseMulti(source, callbacks));
    }

    default List<List<Object>> lists(InputStream source) {
        return collect(callbacks -> parseMulti(source, callbacks));
    }

    default List<List<Object>> lists(ByteBuffer source) {
        return collect(callbacks -> parseMulti(source, callbacks));
    }

    default List<List<Object>> lists(MemorySegment source) {
        return collect(callbacks -> parseMulti(source, callbacks));
    }

    default List<List<Object>> lists(Path source) {
        return collect(callbacks -> parseMulti(source, callbacks));
    }

    default List<Map<String, Object>> maps(String source) {
        return collect(callbacks -> parseRecords(source, callbacks));
    }

    default List<Map<String, Object>> maps(byte[] source) {
        return collect(callbacks -> parseRecords(source, callbacks));
    }

    default List<Map<String, Object>> maps(InputStream source) {
        return collect(callbacks -> parseRecords(source, callbacks));
    }

    default List<Map<String, Object>> maps(ByteBuffer source) {
        return collect(callbacks -> parseRecords(source, callbacks));
    }

    default List<Map<String, Object>> maps(MemorySegment source) {
        return collect(callbacks -> parseRecords(source, callbacks));
    }

    default List<Map<String, Object>> maps(Path source) {
        return collect(callbacks -> parseRecords(source, callbacks));
    }

    /// Parses the only line, if there is one
    ///
    /// @return The callbacks after the line, or the given callbacks if there is no line
    /// @throws ReadException If there is more than one line
    private static Callbacks one(Tokens tokens, Callbacks callbacks) {
        if (tokens.done()) {
            return callbacks;
        }
        var walker = Json.instance().parse(tokens, callbacks);
        if (!tokens.done()) {
            throw new ReadException("More than one line", null, tokens.position());
        }
        return walker;
    }

    /// Parses each line, and calls [Callbacks#line()] between lines, as [Json#parseMulti(String, Callbacks)] does
    private static Callbacks all(Tokens tokens, Callbacks callbacks) {
        var walker = callbacks;
        while (!tokens.done()) {
            walker = Json.instance().parse(tokens, walker);
            if (!tokens.done()) {
                walker = walker.line();
            }
        }
        return walker;
    }

    /// Collects the lines that a parse gives to [ValueCallbacks], each as a list or map that cannot be changed
    @SuppressWarnings("unchecked")
    private static <T> List<T> collect(Consumer<Callbacks> parse) {
        var results = new ArrayList<T>();
        parse.accept(new ValueCallbacks(value -> results.add((T)
                switch (value) {
                    case List<?> list -> Collections.unmodifiableList(list);
                    case Map<?, ?> map -> Collections.unmodifiableMap(map);
                    default -> throw new IllegalStateException("Not a line: " + value);
                })));
        return Collections.unmodifiableList(results);
    }

    private static List<Object> first(List<List<Object>> lines) {
        return lines.isEmpty() ? List.of() : lines.getFirst();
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
