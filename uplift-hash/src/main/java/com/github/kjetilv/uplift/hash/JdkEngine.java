package com.github.kjetilv.uplift.hash;

import module java.base;

/// [DigestEngine] on a JDK [MessageDigest]
///
/// @param messageDigest Message digest
record JdkEngine(MessageDigest messageDigest) implements DigestEngine {

    /// Chosen by type: a map lookup would compute the record's hash code and equality on every call
    static EnginePool pool(HashKind<?> kind) {
        return switch (kind) {
            case HashKind.K128 _ -> POOL_128;
            case HashKind.K256 _ -> POOL_256;
        };
    }

    @Override
    public void update(byte[] bytes, int offset, int length) {
        messageDigest.update(bytes, offset, length);
    }

    @Override
    public void update(ByteBuffer buffer) {
        messageDigest.update(buffer);
    }

    /// [MessageDigest#digest()] also resets the digest
    @Override
    public byte[] finish() {
        return messageDigest.digest();
    }

    private static final EnginePool POOL_128 = new EnginePool(() -> create(HashKind.K128));

    private static final EnginePool POOL_256 = new EnginePool(() -> create(HashKind.K256));

    private static DigestEngine create(HashKind<?> kind) {
        try {
            return new JdkEngine(MessageDigest.getInstance(kind.algorithm()));
        } catch (Exception e) {
            throw new IllegalStateException("Expected " + kind.algorithm() + " implementation", e);
        }
    }
}
