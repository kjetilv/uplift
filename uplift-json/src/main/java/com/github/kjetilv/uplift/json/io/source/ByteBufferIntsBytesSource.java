package com.github.kjetilv.uplift.json.io.source;

import module java.base;

import com.github.kjetilv.uplift.json.io.BytesSource;

/// Source over the remaining bytes of a buffer, from its position to its limit. The buffer's position is not
/// changed. A buffer backed by an array is scanned in place.
public final class ByteBufferIntsBytesSource extends AbstractIntsBytesSource {
    /// Creates a source for the buffer: in place for an array-backed buffer, otherwise copying in chunks
    ///
    /// @param bytes Buffer
    /// @return Source
    public static BytesSource of(ByteBuffer bytes) {
        if (bytes.hasArray()) {
            return new ByteArrayIntsBytesSource(
                    bytes.array(), bytes.arrayOffset() + bytes.position(), bytes.remaining());
        }
        return new ByteBufferIntsBytesSource(bytes);
    }

    public ByteBufferIntsBytesSource(ByteBuffer bytes) {
        super(ByteInput.of(bytes));
    }
}
