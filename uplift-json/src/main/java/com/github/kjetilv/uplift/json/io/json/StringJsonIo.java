package com.github.kjetilv.uplift.json.io.json;

import module java.base;

import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.io.sink.StringSink;
import com.github.kjetilv.uplift.json.io.source.ByteInput;
import com.github.kjetilv.uplift.json.io.source.ByteInputBytesSource;

public final class StringJsonIo extends AbstractJsonIo<String, StringBuilder> {

    public StringJsonIo() {
        this(null);
    }

    public StringJsonIo(ReadSession readSession) {
        super(readSession);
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
