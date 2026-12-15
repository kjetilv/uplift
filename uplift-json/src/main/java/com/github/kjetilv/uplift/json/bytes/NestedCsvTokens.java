package com.github.kjetilv.uplift.json.bytes;

import module java.base;

import com.github.kjetilv.uplift.json.Token;
import com.github.kjetilv.uplift.json.Tokens;

/// [CsvTokens] for documents where a column is in a nested value. Reads each row, then sends its tokens from a
/// script made from the header. A nested value with only empty cells is sent as [Token#NULL].
final class NestedCsvTokens implements Tokens {

    private final CsvHeader header;

    private final CsvLexer lexer;

    /// Tokens of one row, in the order they are sent. A value is a placeholder, see [#valueColumns]
    private final Token[] script;

    /// For each position in [#script]: the column of the value, or -1 if the token is sent as it is
    private final int[] valueColumns;

    /// For each position in [#script] with a nested [Token#BEGIN_OBJECT]: the position of its
    /// [Token#END_OBJECT]. Otherwise -1
    private final int[] objectEnds;

    /// For each position in [#script] with a nested [Token#BEGIN_OBJECT]: the columns of its values
    private final int[][] objectColumns;

    /// Values of the current row, by column
    private final Token[] cells;

    /// Position in [#script]. 0 is before a row
    private int position;

    NestedCsvTokens(CsvHeader header) {
        this.header = header;
        this.lexer = header.lexer();
        var tokens = new ArrayList<Token>();
        var values = new ArrayList<Integer>();
        var ends = new HashMap<Integer, Integer>();
        var nestedColumns = new HashMap<Integer, int[]>();
        header.root().script(tokens, values, ends, nestedColumns);
        this.script = tokens.toArray(Token[]::new);
        this.valueColumns = values.stream().mapToInt(Integer::intValue).toArray();
        this.objectEnds = IntStream.range(0, script.length)
                .map(i -> ends.getOrDefault(i, -1))
                .toArray();
        this.objectColumns =
                IntStream.range(0, script.length).mapToObj(nestedColumns::get).toArray(int[][]::new);
        this.cells = new Token[header.columns()];
    }

    @Override
    public long position() {
        return lexer.position();
    }

    @Override
    public boolean done() {
        return position == 0 && header.noMoreRows();
    }

    @Override
    public Token next(boolean fieldName, boolean canonical) {
        if (position == 0) {
            header.beginRow();
            for (var column = 0; column < cells.length; column++) {
                cells[column] = header.cell(column);
            }
        }
        var at = position;
        var valueColumn = valueColumns[at];
        if (valueColumn >= 0) {
            position++;
            return cells[valueColumn];
        }
        var end = objectEnds[at];
        if (end >= 0 && allNull(objectColumns[at])) {
            position = end + 1;
            return Token.NULL;
        }
        position = at + 1 == script.length ? 0 : at + 1;
        return script[at];
    }

    private boolean allNull(int[] columns) {
        for (var column : columns) {
            if (cells[column] != Token.NULL) {
                return false;
            }
        }
        return true;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + header + ", pos " + lexer.position() + "]";
    }
}
