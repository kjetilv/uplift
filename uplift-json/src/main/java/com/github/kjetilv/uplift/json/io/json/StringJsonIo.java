package com.github.kjetilv.uplift.json.io.json;

import module java.base;

import com.github.kjetilv.uplift.json.BytesSource;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.Sink;
import com.github.kjetilv.uplift.json.io.sink.StringSink;
import com.github.kjetilv.uplift.json.io.source.ByteInput;
import com.github.kjetilv.uplift.json.io.source.ByteInputBytesSource;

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
        return new ByteInputBytesSource(ByteInput.of(string));
    }
}
