package com.github.kjetilv.uplift.json.io.csv;

import com.github.kjetilv.uplift.json.io.pull.Tokens;
import java.util.Objects;

/// Base for [CsvTokens]: the header and the lexer. Each subclass sends the tokens of a row in its own way, and
/// implements [#done()] itself, so that the parser loop calls no shared method between rows.
@SuppressWarnings("PackageVisibleField")
abstract sealed class AbstractCsvTokens implements Tokens permits FlatCsvTokens, NestedCsvTokens {
    final CsvHeader header;
    final CsvLexer lexer;

    AbstractCsvTokens(CsvHeader header) {
        this.header = Objects.requireNonNull(header, "header");
        this.lexer = header.lexer();
    }

    @Override
    public final long position() {
        return lexer.position();
    }

    @Override
    public final String toString() {
        return getClass().getSimpleName() + "[" + header + ", pos " + lexer.position() + "]";
    }
}
