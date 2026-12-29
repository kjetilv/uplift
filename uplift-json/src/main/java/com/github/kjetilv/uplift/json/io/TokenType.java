package com.github.kjetilv.uplift.json.io;

import module java.base;

public enum TokenType {
    BEGIN_ARRAY(true),
    BEGIN_OBJECT(true),
    BOOL(true),
    COLON,
    COMMA,
    END_ARRAY,
    END_OBJECT,
    NULL(true),
    NUMBER(true),
    STRING(true);

    public static TokenType[] valueTokens() {
        return Arrays.stream(values()).filter(t -> t.value).toArray(TokenType[]::new);
    }

    private final boolean value;

    TokenType() {
        this(false);
    }

    TokenType(boolean value) {
        this.value = value;
    }

    public boolean isValue() {
        return value;
    }
}
