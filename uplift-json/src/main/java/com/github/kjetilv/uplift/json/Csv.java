package com.github.kjetilv.uplift.json;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.bytes.ByteInput;
import com.github.kjetilv.uplift.json.bytes.CsvTokens;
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
/// `list`, `lists` and `maps` build their values with the callbacks of a [JsonSession], as [Json] does. Use
/// [#instance(JsonSession)] to choose the session, for example one that shares equal values between reads.
///
/// All methods read the whole source before they return. They do not close a source given to them. A [Path] is
/// opened and closed by the method. The lists returned by `list`, `lists` and `maps` cannot be changed, and can
/// contain nulls. With the default session, the lists and maps for each line cannot be changed either. With another
/// session, they are as the session builds them.
@SuppressWarnings("UnusedReturnValue")
public interface Csv {

    Csv INSTANCE = new CsvImpl();

    PullParser PULL_PARSER = new DefaultPullParser();

    static Csv instance() {
        return INSTANCE;
    }

    /// @param jsonSession Session that builds the values for `list`, `lists` and `maps`. Null means the default
    static Csv instance(JsonSession jsonSession) {
        return jsonSession == null ? INSTANCE : new CsvImpl(jsonSession);
    }

    default Callbacks parse(String source, Callbacks callbacks) {
        return parse(bytes(source), callbacks);
    }

    default Callbacks parse(byte[] source, Callbacks callbacks) {
        return singleLine(CsvTokens.arrays(Objects.requireNonNull(source, "source")), callbacks);
    }

    default Callbacks parse(InputStream source, Callbacks callbacks) {
        return singleLine(CsvTokens.arrays(ByteInput.of(source)), callbacks);
    }

    default Callbacks parse(ByteBuffer source, Callbacks callbacks) {
        return singleLine(CsvTokens.arrays(ByteInput.of(source)), callbacks);
    }

    default Callbacks parse(MemorySegment source, Callbacks callbacks) {
        return singleLine(CsvTokens.arrays(ByteInput.of(source)), callbacks);
    }

    default Callbacks parse(Path source, Callbacks callbacks) {
        return read(source, input -> singleLine(CsvTokens.arrays(input), callbacks));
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

    List<Object> list(String source);

    List<Object> list(byte[] source);

    List<Object> list(InputStream source);

    List<Object> list(ByteBuffer source);

    List<Object> list(MemorySegment source);

    List<Object> list(Path source);

    List<List<Object>> lists(String source);

    List<List<Object>> lists(byte[] source);

    List<List<Object>> lists(InputStream source);

    List<List<Object>> lists(ByteBuffer source);

    List<List<Object>> lists(MemorySegment source);

    List<List<Object>> lists(Path source);

    List<Map<String, Object>> maps(String source);

    List<Map<String, Object>> maps(byte[] source);

    List<Map<String, Object>> maps(InputStream source);

    List<Map<String, Object>> maps(ByteBuffer source);

    List<Map<String, Object>> maps(MemorySegment source);

    List<Map<String, Object>> maps(Path source);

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
