package com.github.kjetilv.uplift.json.bytes;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.*;
import com.github.kjetilv.uplift.json.io.ReadException;

/// [Tokens] for CSV with a header row. Each data row gives one object: [Token#BEGIN_OBJECT], then for each
/// column the field, [Token#COLON] and the value, separated by [Token#COMMA], and then [Token#END_OBJECT].
///
/// The header row names the fields. The [Callbacks] resolve the names and give the value type of each field,
/// see [Callbacks#valueType(Token.Field)]. A column with no known field is skipped. Callbacks without a
/// [TokenResolver] get all columns, as strings.
///
/// Cells follow RFC 4180:
/// - Cells are separated by commas. Rows end with `\n`, `\r\n` or the end of the input
/// - A quoted cell may contain commas, line breaks, and quotes written as `""`
/// - An empty cell is [Token#NULL]. For a string field, a quoted empty cell is an empty string
/// - Each row must have as many cells as the header
///
/// Blank lines are ignored. A UTF-8 byte order mark at the start is ignored.
///
/// Numbers may have a sign, and leading zeros. Booleans are `true` or `false`.
public final class CsvTokens implements Tokens {

    private final byte[] bytes;

    private final int end;

    /// [Token.Field], or [Token#SKIP_FIELD] for unknown columns
    private final Token[] fields;

    /// Value type of each column, or null for unknown columns
    private final TokenType[] types;

    private final int lastColumn;

    private int pos;

    private Phase phase = Phase.ROW;

    private int column;

    private byte[] cellBytes;

    private int cellOffset;

    private int cellLength;

    private boolean cellQuoted;

    private byte[] scratch = new byte[64];

    public CsvTokens(byte[] bytes, Callbacks callbacks) {
        this(bytes, 0, bytes.length, callbacks);
    }

    public CsvTokens(byte[] bytes, int offset, int length, Callbacks callbacks) {
        this.bytes = Objects.requireNonNull(bytes, "bytes");
        this.end = Objects.checkFromIndexSize(offset, length, bytes.length) + length;
        this.pos = skipBom(bytes, offset, end);
        var resolver = callbacks.tokenResolver().orElse(null);
        var resolved = header().stream()
                .map(name -> (resolver == null ? TokenResolver.DEFAULT : resolver).get(name))
                .toList();
        this.types = resolved.stream()
                .map(field -> type(field, callbacks, resolver == null))
                .toArray(TokenType[]::new);
        this.fields = IntStream.range(0, types.length)
                .mapToObj(i -> types[i] == null ? Token.SKIP_FIELD : resolved.get(i))
                .toArray(Token[]::new);
        this.lastColumn = fields.length - 1;
    }

    @Override
    public long position() {
        return pos;
    }

    @Override
    public boolean done() {
        if (phase != Phase.ROW) {
            return false;
        }
        while (pos < end && (bytes[pos] == '\n' || bytes[pos] == '\r')) {
            pos++;
        }
        return pos >= end || fields.length == 0;
    }

    @Override
    public Token next(boolean fieldName, boolean canonical) {
        return switch (phase) {
            case ROW -> beginRow();
            case FIELD -> {
                phase = Phase.COLON;
                yield fields[column];
            }
            case COLON -> {
                phase = Phase.VALUE;
                yield Token.COLON;
            }
            case VALUE -> {
                phase = Phase.SEPARATOR;
                yield value();
            }
            case SEPARATOR -> separator();
        };
    }

    private List<String> header() {
        while (pos < end && (bytes[pos] == '\n' || bytes[pos] == '\r')) {
            pos++;
        }
        if (pos >= end) {
            return List.of();
        }
        var names = new ArrayList<String>();
        var rowEnded = false;
        while (!rowEnded) {
            rowEnded = readCell();
            names.add(cellString());
        }
        return List.copyOf(names);
    }

    private Token beginRow() {
        if (done()) {
            throw new ReadException("Unexpected end of input", null, pos);
        }
        column = 0;
        phase = Phase.FIELD;
        return Token.BEGIN_OBJECT;
    }

    private Token value() {
        var start = pos;
        var rowEnded = readCell();
        if (rowEnded != (column == lastColumn)) {
            throw new ReadException(
                    rowEnded ? "Too few cells in row" : "Too many cells in row", "expected " + fields.length, start);
        }
        var type = types[column];
        if (type == null || cellLength == 0 && (!cellQuoted || type != TokenType.STRING)) {
            return Token.NULL;
        }
        return switch (type) {
            case STRING -> new Token.Str(cellString());
            case NUMBER -> new Token.Number(number(start));
            case BOOL -> bool(start);
            default -> throw new IllegalStateException("Unsupported value type: " + type);
        };
    }

    private Token separator() {
        if (column == lastColumn) {
            phase = Phase.ROW;
            return Token.END_OBJECT;
        }
        column++;
        phase = Phase.FIELD;
        return Token.COMMA;
    }

    /// Reads one cell, and the separator or line end after it
    ///
    /// @return True if the cell was the last in its row
    private boolean readCell() {
        if (pos < end && bytes[pos] == '"') {
            quotedCell();
        } else {
            unquotedCell();
        }
        return terminator();
    }

    private void unquotedCell() {
        var i = pos;
        while (i < end && bytes[i] != ',' && bytes[i] != '\n' && bytes[i] != '\r') {
            i++;
        }
        cell(bytes, pos, i - pos, false);
        pos = i;
    }

    private void quotedCell() {
        var start = pos + 1;
        var i = start;
        var escapes = 0;
        while (true) {
            if (i >= end) {
                throw new ReadException("Unterminated quoted cell", null, pos);
            }
            if (bytes[i] == '"') {
                if (i + 1 < end && bytes[i + 1] == '"') {
                    escapes++;
                    i += 2;
                } else {
                    break;
                }
            } else {
                i++;
            }
        }
        if (escapes == 0) {
            cell(bytes, start, i - start, true);
        } else {
            unescape(start, i, i - start - escapes);
        }
        pos = i + 1;
    }

    private void unescape(int from, int to, int length) {
        if (scratch.length < length) {
            scratch = new byte[Math.max(length, scratch.length * 2)];
        }
        var j = 0;
        for (var i = from; i < to; i++) {
            scratch[j++] = bytes[i];
            if (bytes[i] == '"') {
                i++;
            }
        }
        cell(scratch, 0, length, true);
    }

    /// @return True if the row ended
    private boolean terminator() {
        if (pos >= end) {
            return true;
        }
        return switch (bytes[pos]) {
            case ',' -> {
                pos++;
                yield false;
            }
            case '\n' -> {
                pos++;
                yield true;
            }
            case '\r' -> {
                pos++;
                if (pos < end && bytes[pos] == '\n') {
                    pos++;
                }
                yield true;
            }
            default -> throw new ReadException("Unexpected character after quoted cell", null, pos);
        };
    }

    private void cell(byte[] source, int offset, int length, boolean quoted) {
        cellBytes = source;
        cellOffset = offset;
        cellLength = length;
        cellQuoted = quoted;
    }

    private String cellString() {
        return new String(cellBytes, cellOffset, cellLength, UTF_8);
    }

    private Token bool(long start) {
        if (cellIs(TRUE)) {
            return Token.TRUE;
        }
        if (cellIs(FALSE)) {
            return Token.FALSE;
        }
        throw new ReadException("Invalid boolean", "<" + cellString() + ">", start);
    }

    private boolean cellIs(byte[] expected) {
        return Arrays.equals(cellBytes, cellOffset, cellOffset + cellLength, expected, 0, expected.length);
    }

    /// Integers with at most 18 digits are parsed directly. Others go via [BigDecimal].
    ///
    /// @return [Long] for integers in range, [BigInteger] for larger integers, [BigDecimal] otherwise
    private java.lang.Number number(long start) {
        var to = cellOffset + cellLength;
        var negative = cellBytes[cellOffset] == '-';
        var i = negative || cellBytes[cellOffset] == '+' ? cellOffset + 1 : cellOffset;
        var digits = to - i;
        if (digits > 0 && digits <= MAX_SAFE_LONG_DIGITS && allDigits(i, to)) {
            var value = 0L;
            for (var j = i; j < to; j++) {
                value = value * 10 + cellBytes[j] - '0';
            }
            return negative ? -value : value;
        }
        try {
            var number = new BigDecimal(cellString());
            return number.scale() > 0 ? number : integer(number);
        } catch (NumberFormatException e) {
            throw new ReadException("Invalid number", "<" + cellString() + ">", start);
        }
    }

    private boolean allDigits(int from, int to) {
        for (var i = from; i < to; i++) {
            if (cellBytes[i] < '0' || cellBytes[i] > '9') {
                return false;
            }
        }
        return true;
    }

    private enum Phase {
        ROW,
        FIELD,
        COLON,
        VALUE,
        SEPARATOR
    }

    /// Any integer with this many digits or fewer fits in a long
    private static final int MAX_SAFE_LONG_DIGITS = 18;

    private static final byte[] TRUE = "true".getBytes(UTF_8);

    private static final byte[] FALSE = "false".getBytes(UTF_8);

    private static final BigDecimal LONG_MIN = BigDecimal.valueOf(Long.MIN_VALUE);

    private static final BigDecimal LONG_MAX = BigDecimal.valueOf(Long.MAX_VALUE);

    /// @param number Number with scale 0 or less
    /// @return [Long] if in range, otherwise [BigInteger]
    private static java.lang.Number integer(BigDecimal number) {
        return number.compareTo(LONG_MIN) >= 0 && number.compareTo(LONG_MAX) <= 0
                ? number.longValueExact()
                : number.toBigIntegerExact();
    }

    /// @param field   Resolved field, or null if not known
    /// @param untyped True if the callbacks have no resolver. Fields of unknown type are then strings
    /// @return Value type, or null if the column is skipped
    private static TokenType type(Token.Field field, Callbacks callbacks, boolean untyped) {
        if (field == null) {
            return null;
        }
        var type = callbacks.valueType(field);
        if (type == TokenType.BEGIN_OBJECT) {
            throw new ReadException("Nested values are not supported in CSV", "column `" + field.value() + "`");
        }
        return type == null && untyped ? TokenType.STRING : type;
    }

    private static int skipBom(byte[] bytes, int offset, int end) {
        return end - offset >= 3
                        && bytes[offset] == (byte) 0xEF
                        && bytes[offset + 1] == (byte) 0xBB
                        && bytes[offset + 2] == (byte) 0xBF
                ? offset + 3
                : offset;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + fields.length + " columns, pos " + pos + "]";
    }
}
