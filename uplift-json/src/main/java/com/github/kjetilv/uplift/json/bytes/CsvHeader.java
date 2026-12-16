package com.github.kjetilv.uplift.json.bytes;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.Token;
import com.github.kjetilv.uplift.json.TokenResolver;
import com.github.kjetilv.uplift.json.TokenType;
import com.github.kjetilv.uplift.json.io.ReadException;

/// The header of a CSV document: the field and value type of each column, and the nested values they are in.
/// Also reads the cells of the data rows. See [CsvTokens] for the format.
final class CsvHeader {
    /// Reads the header row.
    ///
    /// @param lexer     Lexer, before the header row
    /// @param callbacks Callbacks, to resolve the column names
    /// @return Header
    static CsvHeader read(CsvLexer lexer, Callbacks callbacks) {
        var names = names(lexer);
        var resolver = callbacks.tokenResolver();
        var root = new Group(null);
        var types = new TokenType[names.size()];
        var fields = new Token[names.size()];
        Arrays.fill(fields, Token.SKIP_FIELD);
        for (var column = 0; column < names.size(); column++) {
            var name = names.get(column);
            var columnIndex = column;
            resolver.map(r -> r.get(name))
                    .or(() ->
                            Optional.ofNullable(TokenResolver.DEFAULT.get(name)).filter(_ -> resolver.isEmpty()))
                    .flatMap(field -> locate(callbacks, field, resolver.isEmpty(), List.of()))
                    .ifPresent(location -> {
                        types[columnIndex] = location.type();
                        fields[columnIndex] = location.field();
                        root.add(location.path(), location.field(), columnIndex);
                    });
        }
        return new CsvHeader(lexer, types, fields, root);
    }

    private final CsvLexer lexer;
    /// Number of columns in the header
    private final int columns;
    /// Value type of each column, or null for skipped columns
    private final TokenType[] types;
    /// Field of each column, or [Token#SKIP_FIELD] for skipped columns
    private final Token[] fields;
    /// Values and nested values, in the order they are sent
    private final Group root;
    /// True if no column is in a nested value
    private final boolean flat;

    private CsvHeader(CsvLexer lexer, TokenType[] types, Token[] fields, Group root) {
        this.lexer = lexer;
        this.columns = types.length;
        this.types = types;
        this.fields = fields;
        this.root = root;
        this.flat = root.flat();
    }

    CsvLexer lexer() {
        return lexer;
    }

    int columns() {
        return columns;
    }

    Token[] fields() {
        return fields;
    }

    Group root() {
        return root;
    }

    boolean flat() {
        return flat;
    }

    /// @return True if there are no more data rows
    boolean noMoreRows() {
        return columns == 0 || lexer.skipBlankLines();
    }

    /// Fails if there are no more data rows
    void beginRow() {
        if (noMoreRows()) {
            throw new ReadException("Unexpected end of input", null, lexer.position());
        }
    }

    /// Reads the next cell of the row.
    ///
    /// @param column Column of the cell
    /// @return Value, or [Token#NULL] for an empty cell or a skipped column
    Token cell(int column) {
        var start = lexer.position();
        var rowEnded = lexer.readCell();
        if (rowEnded != (column == columns - 1)) {
            throw new ReadException(
                    rowEnded ? "Too few cells in row" : "Too many cells in row", "expected " + columns, start);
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

    private static final byte[] TRUE = "true".getBytes(UTF_8);
    private static final byte[] FALSE = "false".getBytes(UTF_8);

    private static List<String> names(CsvLexer lexer) {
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

    /// Finds the field for a column: in the callbacks first, then in their nested values.
    ///
    /// @param callbacks Callbacks
    /// @param field     Field resolved from the column name
    /// @param untyped   True if the callbacks have no resolver. Fields of unknown type are then strings
    /// @param path      Nested fields to the callbacks, used to stop at recursive types
    /// @return Location, or empty if the column is skipped
    private static Optional<Location> locate(
            Callbacks callbacks, Token.Field field, boolean untyped, List<Token.Field> path) {
        var type = callbacks.valueType(field);
        if (type == TokenType.STRING || type == TokenType.NUMBER || type == TokenType.BOOL) {
            return Optional.of(new Location(path, field, type));
        }
        if (type == null && untyped) {
            return Optional.of(new Location(path, field, TokenType.STRING));
        }
        return callbacks.nestedFields().stream()
                .filter(nested -> !path.contains(nested))
                .flatMap(nested -> Optional.ofNullable(callbacks.nested(nested))
                        .flatMap(child -> locate(child, field, false, append(path, nested)))
                        .stream())
                .findFirst();
    }

    private static List<Token.Field> append(List<Token.Field> path, Token.Field field) {
        return Stream.concat(path.stream(), Stream.of(field)).toList();
    }

    /// @param path  Nested fields from the root to the field
    /// @param field Field
    /// @param type  Value type
    record Location(List<Token.Field> path, Token.Field field, TokenType type) {}

    /// An object in the script: values and nested objects, in the order of their first column.
    static final class Group {
        /// Field of the nested object, or null for the root
        private final Token.Field field;
        /// [Value] or [Group]
        private final List<Object> members = new ArrayList<>();

        private Group(Token.Field field) {
            this.field = field;
        }

        void script(List<Token> tokens, List<Integer> values, Map<Integer, Integer> ends, Map<Integer, int[]> columns) {
            var begin = tokens.size();
            emit(tokens, values, Token.BEGIN_OBJECT, -1);
            for (var i = 0; i < members.size(); i++) {
                if (i > 0) {
                    emit(tokens, values, Token.COMMA, -1);
                }
                switch (members.get(i)) {
                    case Value(var valueField, var column) -> {
                        emit(tokens, values, valueField, -1);
                        emit(tokens, values, Token.COLON, -1);
                        emit(tokens, values, Token.NULL, column);
                    }
                    case Group group -> {
                        emit(tokens, values, group.field, -1);
                        emit(tokens, values, Token.COLON, -1);
                        group.script(tokens, values, ends, columns);
                    }
                    default -> throw new IllegalStateException("Unknown member: " + members.get(i));
                }
            }
            emit(tokens, values, Token.END_OBJECT, -1);
            if (field != null) {
                ends.put(begin, tokens.size() - 1);
                columns.put(begin, columns().toArray());
            }
        }

        /// @return True if no member is a nested value
        boolean flat() {
            return members.stream().noneMatch(Group.class::isInstance);
        }

        private void add(List<Token.Field> path, Token.Field valueField, int column) {
            if (path.isEmpty()) {
                members.add(new Value(valueField, column));
                return;
            }
            var first = path.getFirst();
            members.stream()
                    .flatMap(member -> member instanceof Group group && group.field.equals(first)
                            ? Stream.of(group)
                            : Stream.empty())
                    .findFirst()
                    .orElseGet(() -> {
                        var group = new Group(first);
                        members.add(group);
                        return group;
                    })
                    .add(path.subList(1, path.size()), valueField, column);
        }

        private IntStream columns() {
            return members.stream().flatMapToInt(member -> switch (member) {
                case Value value -> IntStream.of(value.column());
                case Group group -> group.columns();
                default -> IntStream.empty();
            });
        }

        private static void emit(List<Token> tokens, List<Integer> values, Token token, int column) {
            tokens.add(token);
            values.add(column);
        }
    }

    record Value(Token.Field field, int column) {}

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + columns + " columns]";
    }
}
