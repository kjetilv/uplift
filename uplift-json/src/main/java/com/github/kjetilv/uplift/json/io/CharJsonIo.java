package com.github.kjetilv.uplift.json.io;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.BytesSource;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.bytes.ByteBufferIntsBytesSource;

public final class CharJsonIo extends AbstractJsonIo<char[], char[]> {
    public CharJsonIo() {
        this(null);
    }

    public CharJsonIo(JsonSession jsonSession) {
        super(jsonSession);
    }

    @Override
    protected BytesSource bytesSource(char[] chars) {
        return ByteBufferIntsBytesSource.of(UTF_8.encode(CharBuffer.wrap(chars)));
    }
}
