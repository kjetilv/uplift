package com.github.kjetilv.uplift.json.events;

import module java.base;

import com.github.kjetilv.uplift.json.ObjectWriter;
import com.github.kjetilv.uplift.json.Sink;
import com.github.kjetilv.uplift.json.Sinks;

public final class BytesJsonWriter<R extends Record, O extends OutputStream> extends AbstractJsonWriter<byte[], R, O> {
    public BytesJsonWriter(ObjectWriter<R> objectWriter, O outputStream) {
        super(objectWriter, () -> outputStream);
    }

    public BytesJsonWriter(ObjectWriter<R> objectWriter, Supplier<O> builder) {
        super(objectWriter, builder);
    }

    @Override
    protected Sink output(OutputStream out) {
        return Sinks.stream(out);
    }
}
