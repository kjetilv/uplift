package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.bytes.ByteArrayIntsBytesSource;
import com.github.kjetilv.uplift.json.io.BytesSource;

final class CharJsonIo extends AbstractJsonIo<char[], char[]> {
    CharJsonIo() {
        this(null);
    }

    CharJsonIo(JsonSession jsonSession) {
        super(jsonSession);
    }

    @Override
    protected BytesSource bytesSource(char[] chars) {
        return new ByteArrayIntsBytesSource(new String(chars).getBytes(StandardCharsets.UTF_8));
    }
}
