package com.github.kjetilv.uplift.json.io.sink;

import static com.github.kjetilv.uplift.json.io.sink.Canonical.FALSE;
import static com.github.kjetilv.uplift.json.io.sink.Canonical.TRUE;

import module java.base;

import com.github.kjetilv.uplift.hash.Hash;
import com.github.kjetilv.uplift.json.io.Sink;

/// Base of all [Sink]s. Implements every method of [Sink] on [#accept(String)] and
/// [#length()]. Subclasses override methods to write without allocation.
public abstract sealed class AbstractSink implements Sink
        permits AbstractBufferedSink, AbstractEncodingSink, StringSink {
    @Override
    public Sink write(Object object) {
        switch (object) {
            case null -> writeNull(this);
            case String s -> writeString(this, s);
            case Boolean b -> writeBool(this, b);
            case Number n -> accept(n);
            case Optional<?> o -> o.ifPresentOrElse(this::write, () -> writeNull(this));
            case URI uri -> writeString(this, uri.toASCIIString());
            case URL url -> writeString(this, url.toExternalForm());
            case Hash<?> hash -> writeString(this, hash.digest());
            case UUID uuid -> writeString(this, uuid.toString());
            case Instant instant -> accept(instant.toEpochMilli());
            case Duration duration -> writeString(this, duration.toString());
            case Map<?, ?> map -> writeObject(this, map);
            case List<?> list -> writeList(this, list);
            case Set<?> set -> writeSet(this, set);
            case Collection<?> coll -> writeCollection(this, coll);
            case Iterable<?> it -> writeIterable(this, it);
            case Stream<?> str -> writeList(this, str.toList());
            default -> writeString(this, object.toString());
        }
        return this;
    }

    @Override
    public void accept(Object obj) {
        accept(obj.toString());
    }

    @Override
    public void accept(boolean bool) {
        accept(bool ? TRUE : FALSE);
    }

    @Override
    public void accept(Number number) {
        switch (number) {
            case Long l -> accept(l.longValue());
            case Integer i -> accept(i.longValue());
            case Short s -> accept(s.longValue());
            case Byte b -> accept(b.longValue());
            case Double d -> accept(d.doubleValue());
            case Float f -> accept(f.floatValue());
            default -> accept(number.toString());
        }
    }

    @Override
    public void accept(long value) {
        accept(Long.toString(value));
    }

    @Override
    public void accept(double value) {
        if (Double.isFinite(value)) {
            accept(Double.toString(value));
        } else {
            throw new IllegalArgumentException("Not a JSON number: " + value);
        }
    }

    @Override
    public void accept(float value) {
        if (Float.isFinite(value)) {
            accept(Float.toString(value));
        } else {
            throw new IllegalArgumentException("Not a JSON number: " + value);
        }
    }

    @Override
    public void accept(char c) {
        accept(JsonStrings.string(c));
    }

    @Override
    public Mark mark() {
        var previous = length();
        return () -> previous != length();
    }

    @Override
    public void acceptEscaped(String string) {
        accept(JsonStrings.escape(string));
    }

    @Override
    public void acceptQuoted(String string) {
        accept(quoted(string));
    }

    @Override
    public void acceptField(String field) {
        accept("\"" + JsonStrings.escape(field) + "\":");
    }

    @Override
    public void acceptCsv(String value, char separator) {
        if (value.isEmpty()) {
            accept("\"\"");
        } else if (csvQuoted(value, separator)) {
            accept('"' + value.replace("\"", "\"\"") + '"');
        } else {
            accept(value);
        }
    }

    @Override
    public void close() {}

    /// Up to this length, [Sink#accept(String)] is used for a cell without quotes
    private static final int SHORT_LENGTH = 32;

    /// @param sink      Sink
    /// @param value     Cell value, not empty
    /// @param separator Character between cells
    /// @param encoder   Encoder for the sink
    protected static void writeCsvCell(Sink sink, String value, char separator, Encoder encoder) {
        if (!csvQuoted(value, separator)) {
            if (value.length() <= SHORT_LENGTH) {
                sink.accept(value);
            } else {
                encoder.encode(value, 0, value.length());
            }
            return;
        }
        sink.accept('"');
        var start = 0;
        for (var quote = value.indexOf('"'); quote >= 0; quote = value.indexOf('"', start)) {
            encoder.encode(value, start, quote + 1);
            sink.accept('"');
            start = quote + 1;
        }
        encoder.encode(value, start, value.length());
        sink.accept('"');
    }

    protected static String quoted(String value) {
        return "\"" + JsonStrings.escape(value) + "\"";
    }

    /// @param value     Cell value
    /// @param separator Character between cells
    /// @return Whether the cell must be quoted
    protected static boolean csvQuoted(String value, char separator) {
        // String.indexOf(int) is faster than a loop over the chars, also when it runs four times
        return value.indexOf(separator) >= 0
                || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0
                || value.indexOf('\r') >= 0;
    }

    private static void writeString(Sink sink, String value) {
        sink.accept('"');
        sink.acceptEscaped(value);
        sink.accept('"');
    }

    private static void writeNull(Sink sink) {
        sink.accept(Canonical.NULL);
    }

    private static void writeBool(Sink sink, Boolean bool) {
        sink.accept(bool ? TRUE : FALSE);
    }

    /// Writes the entries that do not [count as null][JsonStrings#writesNull(Object)]. With no such entries, the map
    /// itself is written as `null`.
    private static void writeObject(Sink sink, Map<?, ?> map) {
        var first = true;
        for (var entry : map.entrySet()) {
            var value = entry.getValue();
            if (JsonStrings.writesNull(value)) {
                continue;
            }
            sink.accept(first ? '{' : ',');
            first = false;
            sink.accept('"');
            sink.acceptEscaped(String.valueOf(entry.getKey()));
            sink.accept("\":");
            sink.write(value);
        }
        if (first) {
            writeNull(sink);
        } else {
            sink.accept('}');
        }
    }

    private static void writeIterable(Sink sink, Iterable<?> iterable) {
        var iterator = iterable.iterator();
        if (iterator.hasNext()) {
            writeNonEmptyArray(sink, iterator);
        } else {
            sink.accept("[]");
        }
    }

    private static void writeList(Sink sink, List<?> list) {
        var iterator = list.iterator();
        if (iterator.hasNext()) {
            writeNonEmptyArray(sink, iterator);
        } else {
            sink.accept("[]");
        }
    }

    private static void writeSet(Sink sink, Set<?> list) {
        var iterator = list.iterator();
        if (iterator.hasNext()) {
            writeNonEmptyArray(sink, iterator);
        } else {
            sink.accept("[]");
        }
    }

    private static void writeCollection(Sink sink, Collection<?> collection) {
        var iterator = collection.iterator();
        if (iterator.hasNext()) {
            writeNonEmptyArray(sink, iterator);
        } else {
            sink.accept("[]");
        }
    }

    private static void writeNonEmptyArray(Sink sink, Iterator<?> iterator) {
        sink.accept('[');
        var first = true;
        while (iterator.hasNext()) {
            if (first) {
                first = false;
            } else {
                sink.accept(',');
            }
            sink.write(iterator.next());
        }
        sink.accept(']');
    }

    /// Encodes a range of a string, in the sink's charset
    @FunctionalInterface
    protected interface Encoder {
        /// @param string String
        /// @param from   Start index
        /// @param to     End index, exclusive
        void encode(String string, int from, int to);
    }
}
