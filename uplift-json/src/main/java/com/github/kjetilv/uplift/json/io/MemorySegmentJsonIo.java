package com.github.kjetilv.uplift.json.io;

import module java.base;

import com.github.kjetilv.uplift.json.BytesSource;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.bytes.MemorySegmentIntsBytesSource;

public final class MemorySegmentJsonIo extends AbstractJsonIo<MemorySegment, MemorySegment> {

    public MemorySegmentJsonIo() {
        this(null);
    }

    public MemorySegmentJsonIo(JsonSession jsonSession) {
        super(jsonSession);
    }

    @Override
    protected BytesSource bytesSource(MemorySegment memorySegment) {
        return new MemorySegmentIntsBytesSource(memorySegment);
    }
}
