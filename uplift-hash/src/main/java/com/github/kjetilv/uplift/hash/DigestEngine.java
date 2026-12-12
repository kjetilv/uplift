package com.github.kjetilv.uplift.hash;

import module java.base;

/// One digest state of a [backend][HashBackend]. Not thread-safe: one user at a time, see [EnginePool].
interface DigestEngine {

    /// Add bytes from an array.
    ///
    /// @param bytes  Array
    /// @param offset Start
    /// @param length Number of bytes
    void update(byte[] bytes, int offset, int length);

    /// Add the remaining bytes of a buffer. Moves the position of the buffer to its limit.
    ///
    /// @param buffer Buffer
    void update(ByteBuffer buffer);

    /// Complete the digest. After this call, the engine is ready for new input.
    ///
    /// @return Digest bytes
    byte[] finish();
}
