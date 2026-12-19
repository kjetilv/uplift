package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.bytes.InputStreamIntsBytesSource;
import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.io.StringSink;

public final class StringJsonIo extends AbstractJsonIo<String, StringBuilder> {
    public StringJsonIo() {
        this(null);
    }

    public StringJsonIo(JsonSession jsonSession) {
        super(jsonSession);
    }

    @Override
    protected BytesSource bytesSource(String string) {
        return new InputStreamIntsBytesSource(new ByteArrayInputStream(string.getBytes(StandardCharsets.UTF_8)));
    }

    @Override
    protected Sink bytesSink(StringBuilder stringBuilder) {
        return new StringSink(stringBuilder);
    }
}
