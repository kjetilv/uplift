package com.github.kjetilv.uplift.json.io.common;

import module java.base;

/// Copies bytes into a segment, from offset 0. A copy that does not fit throws [IndexOutOfBoundsException].
public final class MemorySegmentOutputStream extends OutputStream {
    private final MemorySegment memorySegment;
    private long offset;

    public MemorySegmentOutputStream(MemorySegment memorySegment) {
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
