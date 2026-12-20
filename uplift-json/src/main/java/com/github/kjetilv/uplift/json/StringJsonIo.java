package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.bytes.InputStreamIntsBytesSource;
import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.io.StringSink;

final class StringJsonIo extends AbstractJsonIo<String, StringBuilder> {

    StringJsonIo() {
        this(null);
    }

    StringJsonIo(JsonSession jsonSession) {
        super(jsonSession);
    }

    @Override
    protected Sink bytesSink(StringBuilder stringBuilder) {
        return new StringSink(stringBuilder);
    }

    @Override
    protected BytesSource bytesSource(String string) {
        return new InputStreamIntsBytesSource(new ByteArrayInputStream(string.getBytes(StandardCharsets.UTF_8)));
    }
}
