package com.github.kjetilv.uplift.json.rw.records;

import module java.base;

import com.github.kjetilv.uplift.json.io.ObjectWriter;
import com.github.kjetilv.uplift.json.io.sink.ChunkedTransferByteChannelSink;
import com.github.kjetilv.uplift.json.rw.RecordWriter;
import com.github.kjetilv.uplift.json.rw.json.JsonFieldEvents;

public final class ChunkedChannelWriter<R extends Record> implements RecordWriter<Void, R, WritableByteChannel> {
    private final Charset charset;
    private final int bufferSize;
    private final ObjectWriter<R> objectWriter;

    public ChunkedChannelWriter(Charset charset, int bufferSize, ObjectWriter<R> objectWriter) {
        this.charset = charset;
        this.bufferSize = bufferSize;
        this.objectWriter = objectWriter;
    }

    @Override
    public WritableByteChannel write(R r, WritableByteChannel out) {
        try (var sink = new ChunkedTransferByteChannelSink(out, charset, bufferSize)) {
            var events = new JsonFieldEvents(sink);
            objectWriter.write(r, events);
        }
        return out;
    }
}
