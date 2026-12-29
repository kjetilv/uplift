package com.github.kjetilv.uplift.json.rw.csv;

import module java.base;

import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.io.FieldEvents;
import com.github.kjetilv.uplift.json.io.ObjectWriter;
import com.github.kjetilv.uplift.json.io.Sink;

/// Writes the fields of one record as one CSV row to a [Sink], see RFC 4180. One instance writes all rows of a
/// document, since [#done()] ends the row and starts the next one.
///
/// * Every field gives a cell, in the order of the events. A null value gives an empty cell, so the columns do not
///   shift.
/// * A string is quoted when it contains the separator, a quote, `\r` or `\n`. A quote in it is doubled. An empty
/// string is
///   written as `""`, because the reader reads an empty cell as null.
/// * After [#header()], the next row has the field names in place of the values.
/// * A row ends with `\n`.
/// * The fields of a nested record are cells in the same row, see [#object(String, Record, ObjectWriter)].
/// * Arrays, lists and maps have no CSV form, and throw [UnsupportedOperationException].
///
/// Not thread-safe.
public final class CsvFieldEvents implements FieldEvents {
    private final Sink sink;
    private final char separator;
    /// Whether the current row has the field names
    private boolean header;
    /// Whether a cell is written in the current row, so the next one needs a separator
    private boolean started;
    /// Number of nested values being written. Their end is not the end of the row
    private int depth;

    public CsvFieldEvents(Sink sink, CsvFormat format) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.separator = format == null ? DEFAULT_SEPARATOR : format.separator();
    }

    /// Makes the next row a header row, with the field names in place of the values
    public void header() {
        this.header = true;
    }

    @Override
    public FieldEvents stringArray(String field, char[] values) {
        throw unsupported(field, "an array");
    }

    @Override
    public <T> FieldEvents stringArray(String field, T[] values, Function<T, String> toString) {
        throw unsupported(field, "an array");
    }

    @Override
    public FieldEvents string(String field, String value) {
        if (cell(field) && value != null) {
            text(value);
        }
        return this;
    }

    @Override
    public FieldEvents number(String field, Number value) {
        if (cell(field) && value != null) {
            sink.accept(value);
        }
        return this;
    }

    @Override
    public FieldEvents bool(String field, Boolean value) {
        if (cell(field) && value != null) {
            sink.accept(value.booleanValue());
        }
        return this;
    }

    @Override
    public FieldEvents numberArray(String field, List<? extends Number> values) {
        throw unsupported(field, "a list");
    }

    @Override
    public FieldEvents boolArray(String field, List<Boolean> values) {
        throw unsupported(field, "a list");
    }

    @Override
    public FieldEvents numberArray(String field, double[] values) {
        throw unsupported(field, "an array");
    }

    @Override
    public FieldEvents numberArray(String field, short[] values) {
        throw unsupported(field, "an array");
    }

    @Override
    public FieldEvents numberArray(String field, Number[] values) {
        throw unsupported(field, "an array");
    }

    @Override
    public <T> FieldEvents numberArray(String field, T[] values, Function<T, Number> toNumber) {
        throw unsupported(field, "an array");
    }

    @Override
    public <T> FieldEvents boolArray(String field, T[] value, Function<T, Boolean> toBool) {
        throw unsupported(field, "an array");
    }

    @Override
    public FieldEvents numberArray(String field, long[] values) {
        throw unsupported(field, "an array");
    }

    @Override
    public FieldEvents numberArray(String field, int[] values) {
        throw unsupported(field, "an array");
    }

    @Override
    public FieldEvents numberArray(String field, float[] values) {
        throw unsupported(field, "an array");
    }

    @Override
    public FieldEvents numberArray(String field, byte[] values) {
        throw unsupported(field, "an array");
    }

    @Override
    public FieldEvents boolArray(String field, boolean[] value) {
        throw unsupported(field, "an array");
    }

    @Override
    public FieldEvents stringArray(String field, String[] values) {
        throw unsupported(field, "an array");
    }

    @Override
    public FieldEvents stringArray(String field, List<String> values) {
        throw unsupported(field, "a list");
    }

    @Override
    public <R extends Record> FieldEvents objectArray(String field, R[] values, ObjectWriter<R> writer) {
        throw unsupported(field, "an array");
    }

    @Override
    public FieldEvents map(String field, Map<?, ?> value, ObjectWriter<Map<?, ?>> writer) {
        throw unsupported(field, "a map");
    }

    /// Writes the fields of the nested value as cells in the same row. A null value, and the header row, give
    /// one cell for each field.
    @Override
    public <R extends Record> FieldEvents object(String field, R value, ObjectWriter<R> writer) {
        depth++;
        try {
            if (header || value == null) {
                writer.writeNull(this);
            } else {
                writer.write(value, this);
            }
        } finally {
            depth--;
        }
        return this;
    }

    @Override
    public <R extends Record> FieldEvents objectArray(String field, List<? extends R> values, ObjectWriter<R> writer) {
        throw unsupported(field, "a list");
    }

    @Override
    public <T> FieldEvents string(String field, T value, Function<T, String> toString) {
        return string(field, header || value == null ? null : toString.apply(value));
    }

    @Override
    public <T> FieldEvents stringArray(String field, List<T> values, Function<T, String> toString) {
        throw unsupported(field, "a list");
    }

    @Override
    public <T> FieldEvents number(String field, T value, Function<T, Number> toNumber) {
        return number(field, header || value == null ? null : toNumber.apply(value));
    }

    @Override
    public <T> FieldEvents numberArray(String field, List<? extends T> values, Function<T, Number> toNumber) {
        throw unsupported(field, "a list");
    }

    @Override
    public <T> FieldEvents bool(String field, T value, Function<T, Boolean> toBool) {
        return bool(field, header || value == null ? null : toBool.apply(value));
    }

    @Override
    public <T> FieldEvents boolArray(String field, List<? extends T> value, Function<T, Boolean> toBool) {
        throw unsupported(field, "a list");
    }

    @Override
    public FieldEvents value(String field, Object value) {
        return switch (value) {
            case null -> string(field, null);
            case CharSequence chars -> string(field, chars.toString());
            case Number number -> number(field, number);
            case Boolean bool -> bool(field, bool);
            default -> throw unsupported(field, "a " + value.getClass().getSimpleName());
        };
    }

    @Override
    public void done() {
        if (depth > 0) {
            return;
        }
        sink.accept('\n');
        header = false;
        started = false;
    }

    /// Starts a cell. In a header row, writes the field name.
    ///
    /// @return True if the caller must write the value
    private boolean cell(String field) {
        if (started) {
            sink.accept(separator);
        } else {
            started = true;
        }
        if (header) {
            text(field);
            return false;
        }
        return true;
    }

    private void text(String value) {
        sink.acceptCsv(value, separator);
    }

    private UnsupportedOperationException unsupported(String field, String kind) {
        return new UnsupportedOperationException(this + " has no form for `" + field + "`, it is " + kind);
    }

    private static final char DEFAULT_SEPARATOR = CsvFormat.DEFAULT.separator();

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + sink
                + " header=" + header + " started=" + started + " depth=" + depth
                + "]";
    }
}
