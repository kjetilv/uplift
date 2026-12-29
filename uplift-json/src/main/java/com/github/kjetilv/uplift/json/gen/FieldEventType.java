package com.github.kjetilv.uplift.json.gen;

import module java.base;

public enum FieldEventType {
    STRING(),
    BOOLEAN("bool"),
    NUMBER(),
    OBJECT();
    private final String name;

    FieldEventType() {
        this(null);
    }

    FieldEventType(String name) {
        this.name = name == null ? name().toLowerCase(Locale.ROOT) : name;
    }

    public String getName() {
        return name;
    }
}
