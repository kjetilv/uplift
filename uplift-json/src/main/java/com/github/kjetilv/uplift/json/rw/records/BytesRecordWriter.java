package com.github.kjetilv.uplift.json.rw.records;

import module java.base;

import com.github.kjetilv.uplift.json.io.ObjectWriter;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.io.Sinks;

public final class BytesRecordWriter<R extends Record, O extends OutputStream>
        extends AbstractRecordWriter<byte[], R, O> {
    public BytesRecordWriter(ObjectWriter<R> objectWriter, O outputStream) {
        super(objectWriter, () -> outputStream);
    }

    public BytesRecordWriter(ObjectWriter<R> objectWriter, Supplier<O> builder) {
        super(objectWriter, builder);
    }

    @Override
    protected Sink output(OutputStream out) {
        return Sinks.stream(out);
    }
}
