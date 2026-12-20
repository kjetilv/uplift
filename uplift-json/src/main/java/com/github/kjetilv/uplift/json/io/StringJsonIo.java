package com.github.kjetilv.uplift.json.io;

import module java.base;

import com.github.kjetilv.uplift.json.BytesSource;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.Sink;
import com.github.kjetilv.uplift.json.bytes.InputStreamIntsBytesSource;

public final class StringJsonIo extends AbstractJsonIo<String, StringBuilder> {

    public StringJsonIo() {
        this(null);
    }

    public StringJsonIo(JsonSession jsonSession) {
        super(jsonSession);
    }

    @Override
    protected Sink bytesSink(StringBuilder stringBuilder) {
        return new StringSink(stringBuilder);
    }

    @Override
    protected BytesSource bytesSource(String string) {
        return new InputStreamIntsBytesSource(string. new ByteArrayInputStream(string.getBytes(StandardCharsets.UTF_8)));
    }
}
