package com.github.kjetilv.uplift.json.rw.records;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.source.InputStreamIntsBytesSource;

public final class InputStreamRecordReader<R extends Record> extends AbstractRecordReader<InputStream, R> {
    public InputStreamRecordReader(Function<Consumer<R>, Callbacks> callbacksInitializer) {
        this(callbacksInitializer, null);
    }

    public InputStreamRecordReader(Function<Consumer<R>, Callbacks> callbacksInitializer, ReadSession readSession) {
        super(callbacksInitializer, readSession);
    }

    @Override
    protected BytesSource input(InputStream source) {
        return new InputStreamIntsBytesSource(source);
    }
}
