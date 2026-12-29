package com.github.kjetilv.uplift.json.io.csv;

import module java.base;

import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.io.Sink;

/// Writes plain values as CSV, so that [com.github.kjetilv.uplift.json.CsvIo] reads them back as equal values, when
/// the values have the types that the reader gives. Other number types read back as [Long], [BigInteger] or
/// [BigDecimal].
///
/// The JSON number check in [#jsonNumber(String)] is a copy of the check in the CSV lexer, for chars in place of
/// bytes. The two must accept the same strings.
///
/// The input is an [Iterable]. Its first element decides the shape:
///
/// - A [Map]: the keys of the first map are the header row. Each map gives one row, with its values in the order of
///   the header. A header key that a map does not have gives an empty cell. A key that is not in the header throws
///   [IllegalArgumentException]. This is the reverse of `maps`
/// - A [List]: each list gives one row. There is no header row. This is the reverse of `lists`
/// - Any other value, or null: the iterable is one row. This is the reverse of `list`
///
/// An empty iterable gives no output. An element with another shape than the first throws [IllegalArgumentException].
///
/// Cells:
///
/// - null gives an empty cell
/// - A string is quoted if it is empty, if it has the separator, `"`, `\r` or `\n`, or if it starts with a byte order
/// mark. A
///   quote in it is doubled. It is also quoted if the reader would give it another type: `true`, `false` and JSON
///   numbers. Header names are read as text, so they are quoted only for the first reasons
/// - Numbers and booleans are written as in JSON
/// - Other values throw [IllegalArgumentException]
///
/// A row ends with `\n`. A row with no cells, or with one empty cell, is a blank line. The reader skips blank lines,
/// so such a row is lost on the way back.
final class CsvRows {

    /// @param object Rows
    /// @param sink   Sink
    /// @param format Format, or null for [CsvFormat#DEFAULT]
    /// @throws IllegalArgumentException If the object is not an iterable, or has no CSV form
    static void write(Object object, Sink sink, CsvFormat format) {
        new CsvRows(sink, format).write(object);
    }

    private final Sink sink;
    private final char separator;

    private CsvRows(Sink sink, CsvFormat format) {
        this.sink = sink;
        this.separator = (format == null ? CsvFormat.DEFAULT : format).separator();
    }

    private void write(Object object) {
        if (!(object instanceof Iterable<?> iterable)) {
            throw new IllegalArgumentException("Not an iterable: " + object);
        }
        var iterator = iterable.iterator();
        if (!iterator.hasNext()) {
            return;
        }
        var first = iterator.next();
        switch (first) {
            case Map<?, ?> map -> maps(map, iterator);
            case List<?> list -> lists(list, iterator);
            case null, default -> row(first, iterator);
        }
    }

    private void maps(Map<?, ?> first, Iterator<?> rest) {
        if (first.isEmpty()) {
            throw new IllegalArgumentException("The first map has no keys, so there is no header");
        }
        var keys = first.keySet().toArray();
        for (var i = 0; i < keys.length; i++) {
            separate(i);
            text(String.valueOf(keys[i]), true);
        }
        sink.accept('\n');
        mapRow(first, keys, first, 0);
        for (var index = 1; rest.hasNext(); index++) {
            if (rest.next() instanceof Map<?, ?> map) {
                mapRow(map, keys, first, index);
            } else {
                throw new IllegalArgumentException("Element " + index + " is not a map");
            }
        }
    }

    private void mapRow(Map<?, ?> map, Object[] keys, Map<?, ?> header, int index) {
        var present = 0;
        for (var i = 0; i < keys.length; i++) {
            separate(i);
            var value = map.get(keys[i]);
            if (value != null || map.containsKey(keys[i])) {
                present++;
            }
            cell(value);
        }
        sink.accept('\n');
        if (present < map.size()) {
            var extra = map.keySet().stream()
                    .filter(key -> !header.containsKey(key))
                    .toList();
            throw new IllegalArgumentException("Element " + index + " has keys that are not in the header: " + extra);
        }
    }

    private void lists(List<?> first, Iterator<?> rest) {
        listRow(first);
        for (var index = 1; rest.hasNext(); index++) {
            if (rest.next() instanceof List<?> list) {
                listRow(list);
            } else {
                throw new IllegalArgumentException("Element " + index + " is not a list");
            }
        }
    }

    private void listRow(List<?> list) {
        var i = 0;
        for (var value : list) {
            separate(i++);
            cell(value);
        }
        sink.accept('\n');
    }

    private void row(Object first, Iterator<?> rest) {
        cell(first);
        while (rest.hasNext()) {
            sink.accept(separator);
            cell(rest.next());
        }
        sink.accept('\n');
    }

    private void separate(int i) {
        if (i > 0) {
            sink.accept(separator);
        }
    }

    private void cell(Object value) {
        switch (value) {
            case null -> {}
            case CharSequence chars -> text(chars.toString(), false);
            case Number number -> sink.accept(number);
            case Boolean bool -> sink.accept(bool.booleanValue());
            default ->
                throw new IllegalArgumentException("A " + value.getClass().getName() + " has no CSV form: " + value);
        }
    }

    /// @param header True for a header name, which the reader reads as text
    private void text(String value, boolean header) {
        if (value.startsWith(BOM) || !header && readAsOtherType(value)) {
            sink.accept('"' + value.replace("\"", "\"\"") + '"');
        } else {
            sink.acceptCsv(value, separator);
        }
    }

    private static final String BOM = "\uFEFF";

    /// @return true iff the reader reads the unquoted value as a boolean or a number
    private static boolean readAsOtherType(String value) {
        return value.equals("true") || value.equals("false") || jsonNumber(value);
    }

    /// Checks the value against the JSON number grammar, as the CSV lexer does: an optional `-`, then `0` or digits
    /// that do not start with `0`, then optionally a point with digits, then optionally an exponent.
    private static boolean jsonNumber(String value) {
        var to = value.length();
        var i = to > 0 && value.charAt(0) == '-' ? 1 : 0;
        if (i == to) {
            return false;
        }
        if (value.charAt(i) == '0') {
            i++;
        } else {
            var end = digits(value, i);
            if (end == i) {
                return false;
            }
            i = end;
        }
        if (i < to && value.charAt(i) == '.') {
            var end = digits(value, i + 1);
            if (end == i + 1) {
                return false;
            }
            i = end;
        }
        if (i < to && (value.charAt(i) == 'e' || value.charAt(i) == 'E')) {
            i++;
            if (i < to && (value.charAt(i) == '+' || value.charAt(i) == '-')) {
                i++;
            }
            var end = digits(value, i);
            if (end == i) {
                return false;
            }
            i = end;
        }
        return i == to;
    }

    private static int digits(String value, int from) {
        var i = from;
        while (i < value.length() && value.charAt(i) >= '0' && value.charAt(i) <= '9') {
            i++;
        }
        return i;
    }
}
