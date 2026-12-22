package com.github.kjetilv.uplift.json.io.source;

import module java.base;

/// Input for a streaming source. The source calls it only when its window is consumed.
@FunctionalInterface
public interface ByteInput {
    /// @param stream Stream, read in chunks
    /// @return Input
    static ByteInput of(InputStream stream) {
        Objects.requireNonNull(stream, "stream");
        return (dst, offset, length) -> {
            try {
                return stream.read(dst, offset, length);
            } catch (Exception e) {
                throw new IllegalStateException("Failed to read from " + stream, e);
            }
        };
    }

    /// @param channel Channel
    /// @param length  Number of bytes to read. The input never reads past this
    /// @return Input
    static ByteInput of(ReadableByteChannel channel, long length) {
        return new ChannelInput(channel, length);
    }

    /// @param buffer Buffer. The input reads from its position to its limit, and does not change its position
    /// @return Input
    static ByteInput of(ByteBuffer buffer) {
        return new ByteBufferInput(buffer);
    }

    /// @param segment Segment, copied in chunks
    /// @return Input
    static ByteInput of(MemorySegment segment) {
        return new MemorySegmentInput(segment);
    }

    /// @param string String, encoded as UTF-8 in chunks. A surrogate without its pair becomes `?`, as with
    ///               [String#getBytes(java.nio.charset.Charset)]
    /// @return Input
    static ByteInput of(String string) {
        return new StringInput(string);
    }

    /// @param dst    Buffer
    /// @param offset Start in buffer
    /// @param length Maximum number of bytes
    /// @return Number of bytes read, or -1 at the end of input
    int read(byte[] dst, int offset, int length);
}
