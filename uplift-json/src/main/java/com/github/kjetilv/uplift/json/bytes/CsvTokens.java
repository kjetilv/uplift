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

    private final CsvLexer lexer;

    /// [Token.Field], or [Token#SKIP_FIELD] for unknown columns
    private final Token[] fields;

    /// Value type of each column, or null for unknown columns
    private final TokenType[] types;

    private final int lastColumn;

    private Phase phase = Phase.ROW;

    private int column;

    public CsvTokens(byte[] bytes, Callbacks callbacks) {
        this(bytes, 0, bytes.length, callbacks);
    }

    public CsvTokens(byte[] bytes, int offset, int length, Callbacks callbacks) {
        this(new CsvLexer(bytes, offset, length), callbacks);
    }

    /// @param input     Streaming input
    /// @param callbacks Callbacks, to resolve the header
    public CsvTokens(ByteInput input, Callbacks callbacks) {
        this(new CsvLexer(input), callbacks);
    }

    private CsvTokens(CsvLexer lexer, Callbacks callbacks) {
        this.lexer = lexer;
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
        return lexer.position();
    }

    @Override
    public boolean done() {
        if (phase != Phase.ROW) {
            return false;
        }
        return fields.length == 0 || lexer.skipBlankLines();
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
        if (lexer.skipBlankLines()) {
            return List.of();
        }
        var names = new ArrayList<String>();
        var rowEnded = false;
        while (!rowEnded) {
            rowEnded = lexer.readCell();
            names.add(lexer.string());
        }
        return List.copyOf(names);
    }

    private Token beginRow() {
        if (done()) {
            throw new ReadException("Unexpected end of input", null, lexer.position());
        }
        column = 0;
        phase = Phase.FIELD;
        return Token.BEGIN_OBJECT;
    }

    private Token value() {
        var start = lexer.position();
        var rowEnded = lexer.readCell();
        if (rowEnded != (column == lastColumn)) {
            throw new ReadException(
                    rowEnded ? "Too few cells in row" : "Too many cells in row", "expected " + fields.length, start);
        }
        var type = types[column];
        if (type == null || lexer.empty() && (!lexer.quoted() || type != TokenType.STRING)) {
            return Token.NULL;
        }
        return switch (type) {
            case STRING -> new Token.Str(lexer.string());
            case NUMBER -> number(start);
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

    private Token bool(long start) {
        if (lexer.is(TRUE)) {
            return Token.TRUE;
        }
        if (lexer.is(FALSE)) {
            return Token.FALSE;
        }
        throw new ReadException("Invalid boolean", "<" + lexer.string() + ">", start);
    }

    private Token number(long start) {
        var number = lexer.number();
        if (number == null) {
            throw new ReadException("Invalid number", "<" + lexer.string() + ">", start);
        }
        return new Token.Number(number);
    }

    private enum Phase {
        ROW,
        FIELD,
        COLON,
        VALUE,
        SEPARATOR
    }

    private static final byte[] TRUE = "true".getBytes(UTF_8);

    private static final byte[] FALSE = "false".getBytes(UTF_8);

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

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + fields.length + " columns, pos " + lexer.position() + "]";
    }
}
