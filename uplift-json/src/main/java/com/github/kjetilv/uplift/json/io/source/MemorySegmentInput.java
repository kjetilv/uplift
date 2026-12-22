package com.github.kjetilv.uplift.json.io.source;

import module java.base;

/// Input from a memory segment, copied in chunks
final class MemorySegmentInput implements ByteInput {
    private final MemorySegment segment;
    private long next;

    MemorySegmentInput(MemorySegment segment) {
        this.segment = Objects.requireNonNull(segment, "segment");
    }

    @Override
    @SuppressWarnings("NumericCastThatLosesPrecision")
    public int read(byte[] dst, int offset, int length) {
        var remaining = segment.byteSize() - next;
        if (remaining <= 0) {
            return -1;
        }
        var count = (int) Math.min(length, remaining);
        MemorySegment.copy(segment, ValueLayout.JAVA_BYTE, next, dst, offset, count);
        next += count;
        return count;
    }
}
