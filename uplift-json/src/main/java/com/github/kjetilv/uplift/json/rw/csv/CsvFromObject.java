package com.github.kjetilv.uplift.json.rw.csv;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.io.Token;
import com.github.kjetilv.uplift.json.io.TokenResolver;
import com.github.kjetilv.uplift.json.io.TokenType;

/// Invokes callback methods for one CSV row, given as a [Map] from column name to value. This is the shape of the
/// rows from [com.github.kjetilv.uplift.json.CsvIo#maps(Object)].
///
/// Columns are matched to fields as in [com.github.kjetilv.uplift.json.io.csv.CsvTokens]:
///
/// - A column with no known field is skipped
/// - A column can name a field of a nested value, see [Callbacks#nested(Token.Field)]. The fields of a nested value
///   are sent as one nested object, in the place of the first of its columns. If all its values are null, the nested
///   value is null
/// - Callbacks without a [TokenResolver] get every column as a field, and each value with its own type
///
/// A string field gets a number or a boolean as text, because a plain read of a cell such as `42` gives a number.
/// The text is that of [Object#toString()], so it can differ from the text of the cell: `1e3` gives `1E+3`.
///
/// Other values that do not have the type of their field throw [IllegalStateException]. This includes maps and lists,
/// because they have no CSV form. It also includes text for a number field: the CSV reader accepts cells such as `007`
/// and `+5` for a number field, but a plain read gives them as strings.
public final class CsvFromObject implements Consumer<Object> {
    private final Callbacks callbacks;

    public CsvFromObject(Callbacks callbacks) {
        this.callbacks = Objects.requireNonNull(callbacks, "callbacks");
    }

    @Override
    public void accept(Object value) {
        if (value instanceof Map<?, ?> map) {
            doObject(callbacks, cells(map), 0);
        } else {
            throw new IllegalStateException("Not a valid row: " + value);
        }
    }

    private List<Cell> cells(Map<?, ?> map) {
        var resolver = callbacks.tokenResolver();
        return map.entrySet().stream()
                .flatMap(entry -> {
                    var name = entry.getKey().toString();
                    var value = entry.getValue();
                    return resolver
                            .map(known -> known.get(name))
                            .flatMap(field -> locate(callbacks, field, List.of(), value))
                            .or(() -> resolver.isPresent()
                                    ? Optional.empty()
                                    : Optional.of(new Cell(List.of(), new Token.Field(name), null, value)))
                            .stream();
                })
                .toList();
    }

    /// Finds the field for a column: in the callbacks first, then in their nested values. The CSV reader looks up
    /// its header in the same way.
    private static Optional<Cell> locate(Callbacks callbacks, Token.Field field, List<Token.Field> path, Object value) {
        var type = callbacks.valueType(field);
        if (type == TokenType.STRING || type == TokenType.NUMBER || type == TokenType.BOOL) {
            return Optional.of(new Cell(path, field, type, value));
        }
        return callbacks.nestedFields().stream()
                .filter(nested -> !path.contains(nested))
                .flatMap(nested -> Optional.ofNullable(callbacks.nested(nested))
                        .flatMap(child -> locate(child, field, append(path, nested), value))
                        .stream())
                .findFirst();
    }

    private static List<Token.Field> append(List<Token.Field> path, Token.Field field) {
        return Stream.concat(path.stream(), Stream.of(field)).toList();
    }

    /// @param cells Cells of the object and its nested objects
    /// @param depth Number of objects around this one
    private static void doObject(Callbacks callbacks, List<Cell> cells, int depth) {
        var objectCallbacks = callbacks.objectStarted();
        cells.stream()
                .collect(Collectors.groupingBy(cell -> cell.fieldAt(depth), LinkedHashMap::new, Collectors.toList()))
                .forEach((field, members) -> {
                    objectCallbacks.field(field);
                    if (members.stream().allMatch(cell -> cell.value() == null)) {
                        objectCallbacks.nuul();
                    } else if (members.getFirst().nestedAt(depth)) {
                        doObject(objectCallbacks, members, depth + 1);
                    } else {
                        members.forEach(cell -> doValue(objectCallbacks, cell));
                    }
                });
        objectCallbacks.objectEnded();
    }

    private static void doValue(Callbacks callbacks, Cell cell) {
        var type = cell.type();
        switch (cell.value()) {
            case null -> callbacks.nuul();
            case String string when type == null || type == TokenType.STRING -> callbacks.string(new Token.Str(string));
            case Number number
            when type == null || type == TokenType.NUMBER -> callbacks.number(new Token.Number(number));
            case Boolean bool when type == null || type == TokenType.BOOL -> callbacks.bool(bool);
            case Number number when type == TokenType.STRING -> callbacks.string(new Token.Str(number.toString()));
            case Boolean bool when type == TokenType.STRING -> callbacks.string(new Token.Str(bool.toString()));
            case Object value ->
                throw new IllegalStateException(
                        "Not a valid value for `" + cell.field().value() + "`: " + value + " of " + value.getClass());
        }
    }

    /// @param path  Nested fields from the row to the field
    /// @param field Field
    /// @param type  Value type, or null if the value has its own type
    /// @param value Value
    private record Cell(List<Token.Field> path, Token.Field field, TokenType type, Object value) {
        private boolean nestedAt(int depth) {
            return path.size() > depth;
        }

        /// @return Field of the object at the depth: the nested field, or the field of the value
        private Token.Field fieldAt(int depth) {
            return nestedAt(depth) ? path.get(depth) : field;
        }
    }
}
