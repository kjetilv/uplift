package com.github.kjetilv.uplift.json.bytes;

import com.github.kjetilv.uplift.json.Token;
import com.github.kjetilv.uplift.json.Tokens;

/// [CsvTokens] for documents where no column is in a nested value. Sends each cell as it is read. A skipped
/// column is sent as [Token#SKIP_FIELD] with a [Token#NULL] value.
final class FlatCsvTokens implements Tokens {

    private final CsvHeader header;

    private final CsvLexer lexer;

    private final Token[] fields;

    private final int lastColumn;

    private Phase phase = Phase.ROW;

    private int column;

    FlatCsvTokens(CsvHeader header) {
        this.header = header;
        this.lexer = header.lexer();
        this.fields = header.fields();
        this.lastColumn = header.columns() - 1;
    }

    @Override
    public long position() {
        return lexer.position();
    }

    @Override
    public boolean done() {
        return phase == Phase.ROW && header.noMoreRows();
    }

    @Override
    public Token next(boolean fieldName, boolean canonical) {
        return switch (phase) {
            case ROW -> {
                header.beginRow();
                column = 0;
                phase = Phase.FIELD;
                yield Token.BEGIN_OBJECT;
            }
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
                yield header.cell(column);
            }
            case SEPARATOR -> {
                if (column == lastColumn) {
                    phase = Phase.ROW;
                    yield Token.END_OBJECT;
                }
                column++;
                phase = Phase.FIELD;
                yield Token.COMMA;
            }
        };
    }

    private enum Phase {
        ROW,
        FIELD,
        COLON,
        VALUE,
        SEPARATOR
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + header + ", pos " + lexer.position() + "]";
    }
}
