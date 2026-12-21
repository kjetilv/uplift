package com.github.kjetilv.uplift.json.io;

import module java.base;

import com.github.kjetilv.uplift.json.BytesSource;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.Sink;
import com.github.kjetilv.uplift.json.bytes.ByteBufferIntsBytesSource;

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

    public ByteBufferJsonIo(JsonSession jsonSession) {
        this(jsonSession, null);
    }

    public ByteBufferJsonIo(JsonSession jsonSession, Charset charset) {
        super(jsonSession);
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
        return Sink.stream(new ByteBufferOutputStream(byteBuffer), charset);
    }

    @Override
    protected BytesSource bytesSource(ByteBuffer byteBuffer) {
        return new ByteBufferIntsBytesSource(byteBuffer);
    }

    /// Puts bytes into the buffer. A put that does not fit throws [BufferOverflowException].
    private static final class ByteBufferOutputStream extends OutputStream {
        private final ByteBuffer byteBuffer;

        private ByteBufferOutputStream(ByteBuffer byteBuffer) {
            this.byteBuffer = Objects.requireNonNull(byteBuffer, "byteBuffer");
        }

        @Override
        public void write(int b) {
            byteBuffer.put((byte) b);
        }

        @Override
        public void write(byte[] bytes, int offset, int length) {
            byteBuffer.put(bytes, offset, length);
        }
    }
}
