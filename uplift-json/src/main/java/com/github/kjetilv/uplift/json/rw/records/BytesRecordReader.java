package com.github.kjetilv.uplift.json.rw.records;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.source.ByteArrayIntsBytesSource;

public final class BytesRecordReader<R extends Record> extends AbstractRecordReader<byte[], R> {
    public BytesRecordReader(Function<Consumer<R>, Callbacks> callbacksInitializer) {
        this(callbacksInitializer, null);
    }

    public BytesRecordReader(Function<Consumer<R>, Callbacks> callbacksInitializer, ReadSession readSession) {
        super(callbacksInitializer, readSession);
    }

    @Override
    protected BytesSource input(byte[] source) {
        return new ByteArrayIntsBytesSource(source);
    }
}
