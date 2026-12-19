package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.callbacks.DefaultJsonSession;

/// Implements the value methods of [Csv] with the callbacks of a [JsonSession], as [JsonImpl] does.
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
}
