package com.github.kjetilv.uplift.json.io.csv;

import module java.base;

import com.github.kjetilv.uplift.json.ReadException;
import com.github.kjetilv.uplift.json.io.Token;
import com.github.kjetilv.uplift.json.io.pull.Tokens;

/// [CsvTokens] for CSV with no header. Each row is an array: [Token#BEGIN_ARRAY], the values separated by
/// [Token#COMMA], then [Token#END_ARRAY]. Each value gets its type from its text, see
/// [CsvHeader#inferred(CsvLexer)]. Rows can have different numbers of cells.
final class ArrayCsvTokens implements Tokens {
    private final CsvLexer lexer;
    private Phase phase = Phase.ROW;
    private boolean rowEnded;

    ArrayCsvTokens(CsvLexer lexer) {
        this.lexer = Objects.requireNonNull(lexer, "lexer");
    }

    @Override
    public Token next(boolean fieldName, boolean canonical) {
        return switch (phase) {
            case ROW -> {
                if (lexer.skipBlankLines()) {
                    throw new ReadException("Unexpected end of input", null, lexer.position());
                }
                phase = Phase.VALUE;
                yield Token.BEGIN_ARRAY;
            }
            case VALUE -> {
                rowEnded = lexer.readCell();
                phase = Phase.SEPARATOR;
                yield CsvHeader.inferred(lexer);
            }
            case SEPARATOR -> {
                if (rowEnded) {
                    phase = Phase.ROW;
                    yield Token.END_ARRAY;
                }
                phase = Phase.VALUE;
                yield Token.COMMA;
            }
        };
    }

    @Override
    public boolean done() {
        return phase == Phase.ROW && lexer.skipBlankLines();
    }

    @Override
    public long position() {
        return lexer.position();
    }

    private enum Phase {
        ROW,
        VALUE,
        SEPARATOR
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[pos " + lexer.position() + "]";
    }
}
