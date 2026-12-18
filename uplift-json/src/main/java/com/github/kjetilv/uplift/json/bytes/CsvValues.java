package com.github.kjetilv.uplift.json.bytes;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.io.ReadException;

/// Reads CSV into plain values, with no record type. Cells follow RFC 4180, as for [CsvTokens]. Blank lines are
/// ignored, and a UTF-8 byte order mark at the start is ignored.
///
/// The type of a value comes from its cell, as in JSON:
/// - A quoted cell is a [String], also if it looks like a number. `""` is an empty string
/// - An empty cell is null
/// - `true` and `false` are [Boolean]
/// - A JSON number is a [Long], or a [BigInteger] if too large for a long, or a [BigDecimal] if it has a
///   fraction. `007`, `+5`, `1.` and `.5` are not JSON numbers
/// - Other cells are strings. This includes `null`, which is the string `"null"`
///
/// The returned lists and maps cannot be changed. They can contain nulls.
public final class CsvValues {

    /// @param input CSV with at most one line
    /// @return Values of the line, or an empty list if there is no line
    /// @throws ReadException If there is more than one line
    public static List<Object> line(ByteInput input) {
        return line(new CsvLexer(input));
    }

    /// @param bytes CSV with at most one line
    /// @return Values of the line, or an empty list if there is no line
    /// @throws ReadException If there is more than one line
    public static List<Object> line(byte[] bytes) {
        return line(new CsvLexer(bytes, 0, bytes.length));
    }

    /// @param input CSV
    /// @return Values of each line. Lines can have different numbers of values
    public static List<List<Object>> lines(ByteInput input) {
        return lines(new CsvLexer(input));
    }

    /// @param bytes CSV
    /// @return Values of each line. Lines can have different numbers of values
    public static List<List<Object>> lines(byte[] bytes) {
        return lines(new CsvLexer(bytes, 0, bytes.length));
    }

    /// @param input CSV with a header row
    /// @return For each line after the header, the values by column name, in header order
    /// @throws ReadException If a column name is repeated, or a line has another number of cells than the header
    public static List<Map<String, Object>> records(ByteInput input) {
        return records(new CsvLexer(input));
    }

    /// @param bytes CSV with a header row
    /// @return For each line after the header, the values by column name, in header order
    /// @throws ReadException If a column name is repeated, or a line has another number of cells than the header
    public static List<Map<String, Object>> records(byte[] bytes) {
        return records(new CsvLexer(bytes, 0, bytes.length));
    }

    private CsvValues() {}

    private static List<Object> line(CsvLexer lexer) {
        if (lexer.skipBlankLines()) {
            return List.of();
        }
        var values = values(lexer);
        if (!lexer.skipBlankLines()) {
            throw new ReadException("More than one line", null, lexer.position());
        }
        return values;
    }

    private static List<List<Object>> lines(CsvLexer lexer) {
        var lines = new ArrayList<List<Object>>();
        while (!lexer.skipBlankLines()) {
            lines.add(values(lexer));
        }
        return Collections.unmodifiableList(lines);
    }

    private static List<Map<String, Object>> records(CsvLexer lexer) {
        if (lexer.skipBlankLines()) {
            return List.of();
        }
        var names = names(lexer);
        var records = new ArrayList<Map<String, Object>>();
        while (!lexer.skipBlankLines()) {
            var start = lexer.position();
            var values = values(lexer);
            if (values.size() != names.size()) {
                throw new ReadException(
                        values.size() < names.size() ? "Too few cells in row" : "Too many cells in row",
                        "expected " + names.size(),
                        start);
            }
            var record = new LinkedHashMap<String, Object>();
            for (var i = 0; i < names.size(); i++) {
                record.put(names.get(i), values.get(i));
            }
            records.add(Collections.unmodifiableMap(record));
        }
        return Collections.unmodifiableList(records);
    }

    /// Reads a header row. A name is the text of its cell, also if it looks like a number.
    private static List<String> names(CsvLexer lexer) {
        var start = lexer.position();
        var names = new ArrayList<String>();
        var rowEnded = false;
        while (!rowEnded) {
            rowEnded = lexer.readCell();
            var name = lexer.string();
            if (names.contains(name)) {
                throw new ReadException("Repeated column name", "`" + name + "`", start);
            }
            names.add(name);
        }
        return List.copyOf(names);
    }

    private static List<Object> values(CsvLexer lexer) {
        var values = new ArrayList<>();
        var rowEnded = false;
        while (!rowEnded) {
            rowEnded = lexer.readCell();
            values.add(value(lexer));
        }
        return Collections.unmodifiableList(values);
    }

    private static Object value(CsvLexer lexer) {
        if (lexer.quoted()) {
            return lexer.string();
        }
        if (lexer.empty()) {
            return null;
        }
        if (lexer.is(TRUE)) {
            return Boolean.TRUE;
        }
        if (lexer.is(FALSE)) {
            return Boolean.FALSE;
        }
        return lexer.jsonNumber() ? lexer.number() : lexer.string();
    }

    private static final byte[] TRUE = "true".getBytes(UTF_8);

    private static final byte[] FALSE = "false".getBytes(UTF_8);
}
