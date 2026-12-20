package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.bytes.MemorySegmentIntsBytesSource;
import com.github.kjetilv.uplift.json.io.BytesSource;

final class MemorySegmentJsonIo extends AbstractJsonIo<MemorySegment, MemorySegment> {

    MemorySegmentJsonIo() {
        this(null);
    }

    MemorySegmentJsonIo(JsonSession jsonSession) {
        super(jsonSession);
    }

    @Override
    protected BytesSource bytesSource(MemorySegment inputStream) {
        return new MemorySegmentIntsBytesSource(inputStream);
    }
}
