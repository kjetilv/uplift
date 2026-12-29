package com.github.kjetilv.uplift.json.rw.records;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.source.ByteArrayIntsBytesSource;

public final class StringRecordReader<R extends Record> extends AbstractRecordReader<String, R> {
    public StringRecordReader(Function<Consumer<R>, Callbacks> callbacksInitializer) {
        this(callbacksInitializer, null);
    }

    public StringRecordReader(Function<Consumer<R>, Callbacks> callbacksInitializer, ReadSession readSession) {
        super(callbacksInitializer, readSession);
    }

    @Override
    protected BytesSource input(String source) {
        return new ByteArrayIntsBytesSource(source.getBytes(UTF_8));
    }
}
