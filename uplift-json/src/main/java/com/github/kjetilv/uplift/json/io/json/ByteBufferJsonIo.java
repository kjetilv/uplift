package com.github.kjetilv.uplift.json.io.json;

import module java.base;

import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.io.Sinks;
import com.github.kjetilv.uplift.json.io.common.ByteBufferOutputStream;
import com.github.kjetilv.uplift.json.io.source.ByteBufferIntsBytesSource;

/// Reads JSON from a byte buffer, and writes JSON into a byte buffer.
///
/// A write starts at the position of the buffer, and moves the position to the end of the JSON. If the JSON
/// does not fit, or the write fails for another reason, the position goes back to where it was, and the
/// exception is thrown.
public final class ByteBufferJsonIo extends AbstractJsonIo<ByteBuffer, ByteBuffer> {

    private final Charset charset;

    public ByteBufferJsonIo() {
        this(null, null);
    }

    public ByteBufferJsonIo(ReadSession readSession) {
        this(readSession, null);
    }

    public ByteBufferJsonIo(ReadSession readSession, Charset charset) {
        super(readSession);
        this.charset = charset;
    }

    @Override
    public long write(Object object, ByteBuffer byteBuffer) {
        var start = byteBuffer.position();
        try {
            return super.write(object, byteBuffer);
        } catch (RuntimeException e) {
            byteBuffer.position(start);
            throw e;
        }
    }

    @Override
    protected Sink bytesSink(ByteBuffer byteBuffer) {
        return Sinks.stream(new ByteBufferOutputStream(byteBuffer), charset);
    }

    @Override
    protected BytesSource bytesSource(ByteBuffer byteBuffer) {
        return new ByteBufferIntsBytesSource(byteBuffer);
    }
}
