package com.github.kjetilv.uplift.json.io.objects;

import module java.base;

import com.github.kjetilv.uplift.json.io.Token;
import com.github.kjetilv.uplift.json.io.TokenResolver;
import com.github.kjetilv.uplift.json.io.pull.Tokens;

/// [Tokens] from a structure of maps, collections, strings, numbers, booleans and nulls. The tokens are the same as
/// for a JSON document with the same content.
///
/// One instance gives one value. For several records, such as CSV rows, use a new instance and new callbacks for each
/// record.
public final class ObjectTokens implements Tokens {
    private final Iterator<Token> tokens;
    private final TokenResolver knownTokens;

    /// @param object      Value
    /// @param knownTokens Resolves field names, see [TokenResolver#orDefault]. Callbacks with a resolver of their own
    ///                    know only the fields from that resolver, and ignore other instances with the same name
    public ObjectTokens(Object object, TokenResolver knownTokens) {
        this.tokens = new TokenStreamer(object);
        this.knownTokens = Objects.requireNonNull(knownTokens, "knownTokens");
    }

    @Override
    public boolean done() {
        return !tokens.hasNext();
    }

    @Override
    public Token next(boolean fieldName, boolean canonical) {
        var token = tokens.next();
        return canonical && token instanceof Token.Field field ? resolve(field) : token;
    }

    private Token resolve(Token.Field field) {
        var resolved = knownTokens.get(field);
        return resolved == null ? Token.SKIP_FIELD : resolved;
    }
}
