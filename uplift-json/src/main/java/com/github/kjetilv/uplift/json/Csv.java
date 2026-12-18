package com.github.kjetilv.uplift.json;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.bytes.ByteInput;
import com.github.kjetilv.uplift.json.bytes.CsvValues;

/// Reads CSV into plain values, with no record type. See [CsvValues] for the format and the value types.
///
/// - `list` reads one line into a list of values
/// - `lists` reads all lines into a list of values for each line
/// - `maps` reads a header line, and gives each following line as a map from column name to value
///
/// All methods read the whole source before they return. They do not close a source given to them. A [Path] is
/// opened and closed by the method.
public interface Csv {

    Csv INSTANCE = new Csv() {};

    static Csv instance() {
        return INSTANCE;
    }

    default List<Object> list(String source) {
        return list(Objects.requireNonNull(source, "source").getBytes(UTF_8));
    }

    default List<Object> list(byte[] source) {
        return CsvValues.line(Objects.requireNonNull(source, "source"));
    }

    default List<Object> list(InputStream source) {
        return CsvValues.line(ByteInput.of(source));
    }

    default List<Object> list(ByteBuffer source) {
        return CsvValues.line(ByteInput.of(source));
    }

    default List<Object> list(MemorySegment source) {
        return CsvValues.line(ByteInput.of(source));
    }

    default List<Object> list(Path source) {
        return read(source, CsvValues::line);
    }

    default List<List<Object>> lists(String source) {
        return lists(Objects.requireNonNull(source, "source").getBytes(UTF_8));
    }

    default List<List<Object>> lists(byte[] source) {
        return CsvValues.lines(Objects.requireNonNull(source, "source"));
    }

    default List<List<Object>> lists(InputStream source) {
        return CsvValues.lines(ByteInput.of(source));
    }

    default List<List<Object>> lists(ByteBuffer source) {
        return CsvValues.lines(ByteInput.of(source));
    }

    default List<List<Object>> lists(MemorySegment source) {
        return CsvValues.lines(ByteInput.of(source));
    }

    default List<List<Object>> lists(Path source) {
        return read(source, CsvValues::lines);
    }

    default List<Map<String, Object>> maps(String source) {
        return maps(Objects.requireNonNull(source, "source").getBytes(UTF_8));
    }

    default List<Map<String, Object>> maps(byte[] source) {
        return CsvValues.records(Objects.requireNonNull(source, "source"));
    }

    default List<Map<String, Object>> maps(InputStream source) {
        return CsvValues.records(ByteInput.of(source));
    }

    default List<Map<String, Object>> maps(ByteBuffer source) {
        return CsvValues.records(ByteInput.of(source));
    }

    default List<Map<String, Object>> maps(MemorySegment source) {
        return CsvValues.records(ByteInput.of(source));
    }

    default List<Map<String, Object>> maps(Path source) {
        return read(source, CsvValues::records);
    }

    private static <T> T read(Path path, Function<ByteInput, T> reader) {
        try (var channel = FileChannel.open(Objects.requireNonNull(path, "path"), StandardOpenOption.READ)) {
            return reader.apply(ByteInput.of(channel, channel.size()));
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read " + path, e);
        }
    }
}
