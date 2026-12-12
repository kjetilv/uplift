package com.github.kjetilv.uplift.edamame.impl;

import com.github.kjetilv.uplift.hash.HashBuilder;
import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.util.Bytes;

enum Tag {
    OBJECT,
    STRING,
    BOOL,
    NUMBER,
    DOUBLE,
    FLOAT,
    LONG,
    INT,
    SHORT,
    BYTE,
    BIG_DECIMAL,
    BIG_INTEGER,
    OTHER_NUMERIC,
    LOCAL_DATE,
    LOCAL_DATE_TIME,
    ZONED_DATETIME,
    OFFSET_TIME,
    OFFSET_DATETIME,
    YEAR,
    YEAR_MONTH,
    MONTH,
    MONTH_DAY,
    DAY_OF_WEEK,
    ERA,
    INSTANT,
    ZONE_OFFSET,
    OTHER_TEMPORAL,
    UUID,
    MAP,
    LIST;

    private final Bytes bytes = new Bytes(new byte[] {(byte) ordinal()});

    Bytes bytes() {
        return bytes;
    }

    <K extends HashKind<K>> HashBuilder<Bytes, K> tag(HashBuilder<Bytes, K> hb) {
        return hb.hash(bytes);
    }
}
