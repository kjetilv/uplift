package com.github.kjetilv.uplift.json.io.source;

import module java.base;

/// Input from the remaining bytes of a buffer, from its position to its limit. The buffer's position is not
/// changed.
final class ByteBufferInput implements ByteInput {
    private final ByteBuffer bytes;
    private int next;

    ByteBufferInput(ByteBuffer bytes) {
        this.bytes = Objects.requireNonNull(bytes, "bytes").slice();
    }

    @Override
    public int read(byte[] dst, int offset, int length) {
        var remaining = bytes.limit() - next;
        if (remaining <= 0) {
            return -1;
        }
        var count = Math.min(length, remaining);
        bytes.get(next, dst, offset, count);
        next += count;
        return count;
    }
}
