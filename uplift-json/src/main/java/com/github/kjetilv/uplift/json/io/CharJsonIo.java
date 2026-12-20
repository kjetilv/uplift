package com.github.kjetilv.uplift.json.io;

import module java.base;

import com.github.kjetilv.uplift.json.BytesSource;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.bytes.ByteArrayIntsBytesSource;

public final class CharJsonIo extends AbstractJsonIo<char[], char[]> {
    public CharJsonIo() {
        this(null);
    }

    public CharJsonIo(JsonSession jsonSession) {
        super(jsonSession);
    }

    @Override
    protected BytesSource bytesSource(char[] chars) {
        return new ByteArrayIntsBytesSource(new String(chars).getBytes(StandardCharsets.UTF_8));
    }
}
