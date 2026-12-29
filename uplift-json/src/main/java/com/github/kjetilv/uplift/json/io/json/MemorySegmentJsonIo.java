package com.github.kjetilv.uplift.json.io.json;

import module java.base;

import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.io.Sinks;
import com.github.kjetilv.uplift.json.io.common.MemorySegmentOutputStream;
import com.github.kjetilv.uplift.json.io.source.MemorySegmentIntsBytesSource;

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

    public MemorySegmentJsonIo(ReadSession readSession) {
        this(readSession, null);
    }

    public MemorySegmentJsonIo(ReadSession readSession, Charset charset) {
        super(readSession);
        this.charset = charset;
    }

    @Override
    protected Sink bytesSink(MemorySegment memorySegment) {
        return Sinks.stream(new MemorySegmentOutputStream(memorySegment), charset);
    }

    @Override
    protected BytesSource bytesSource(MemorySegment memorySegment) {
        return new MemorySegmentIntsBytesSource(memorySegment);
    }
}
