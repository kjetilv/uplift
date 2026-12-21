package com.github.kjetilv.uplift.json.io;

import module java.base;

import com.github.kjetilv.uplift.json.BytesSource;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.Sink;
import com.github.kjetilv.uplift.json.bytes.MemorySegmentIntsBytesSource;

/// Reads JSON from a memory segment, and writes JSON into a memory segment.
///
/// A write starts at offset 0 of the segment. [#write(Object, MemorySegment)] returns the number of bytes
/// written. If the JSON does not fit, the write throws, and the start of the segment can contain a part of the
/// JSON. To write from another offset, write to a [slice][MemorySegment#asSlice(long)] of the segment.
///
/// The charset applies only to writes. Reads are always UTF-8.
public final class MemorySegmentJsonIo extends AbstractJsonIo<MemorySegment, MemorySegment> {

    private final Charset charset;

    public MemorySegmentJsonIo() {
        this(null, null);
    }

    public MemorySegmentJsonIo(JsonSession jsonSession) {
        this(jsonSession, null);
    }

    public MemorySegmentJsonIo(JsonSession jsonSession, Charset charset) {
        super(jsonSession);
        this.charset = charset;
    }

    @Override
    protected Sink bytesSink(MemorySegment memorySegment) {
        return Sink.stream(new MemorySegmentOutputStream(memorySegment), charset);
    }

    @Override
    protected BytesSource bytesSource(MemorySegment memorySegment) {
        return new MemorySegmentIntsBytesSource(memorySegment);
    }

    /// Copies bytes into the segment, from offset 0. A copy that does not fit throws
    /// [IndexOutOfBoundsException].
    private static final class MemorySegmentOutputStream extends OutputStream {
        private final MemorySegment memorySegment;
        private long offset;

        private MemorySegmentOutputStream(MemorySegment memorySegment) {
            this.memorySegment = Objects.requireNonNull(memorySegment, "memorySegment");
        }

        @Override
        public void write(int b) {
            memorySegment.set(ValueLayout.JAVA_BYTE, offset, (byte) b);
            offset++;
        }

        @Override
        public void write(byte[] bytes, int from, int length) {
            MemorySegment.copy(bytes, from, memorySegment, ValueLayout.JAVA_BYTE, offset, length);
            offset += length;
        }
    }
}
