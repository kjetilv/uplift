package com.github.kjetilv.uplift.hash;

import module java.base;

/// [DigestEngine] on an OpenSSL `EVP_MD_CTX`. The context is freed when the engine becomes unreachable.
///
/// Updates and finals are critical downcalls with heap access: they read and write Java arrays directly, without a
/// copy. A critical call delays garbage collection, so large inputs are sent in chunks of [#CHUNK] bytes.
///
/// @param library OpenSSL
/// @param context `EVP_MD_CTX`
/// @param md      `EVP_MD`
/// @param size    Digest size in bytes
record OpenSslEngine(OpenSslLibrary library, MemorySegment context, MemorySegment md, int size)
        implements DigestEngine {

    static EnginePool pool(HashKind<?> kind) {
        return switch (kind) {
            case HashKind.K128 _ -> Pools.POOL_128;
            case HashKind.K256 _ -> Pools.POOL_256;
        };
    }

    static OpenSslEngine create(OpenSslLibrary library, HashKind<?> kind) {
        var md = library.md(kind);
        var context = library.newContext();
        library.init(context, md);
        return new OpenSslEngine(library, context, md, kind.byteCount());
    }

    @Override
    public void update(byte[] bytes, int offset, int length) {
        update(MemorySegment.ofArray(bytes).asSlice(offset, length));
    }

    @Override
    public void update(ByteBuffer buffer) {
        update(MemorySegment.ofBuffer(buffer));
        buffer.position(buffer.limit());
    }

    @Override
    public byte[] finish() {
        var digest = new byte[size];
        library.finish(context, digest);
        library.init(context, md);
        return digest;
    }

    private void update(MemorySegment data) {
        var length = data.byteSize();
        for (var position = 0L; position < length; position += CHUNK) {
            library.update(context, data.asSlice(position, Math.min(CHUNK, length - position)));
        }
    }

    private static final long CHUNK = 256 * 1024;

    private static final class Pools {

        private static final EnginePool POOL_128 =
                new EnginePool(() -> create(OpenSslLibrary.require(), HashKind.K128));

        private static final EnginePool POOL_256 =
                new EnginePool(() -> create(OpenSslLibrary.require(), HashKind.K256));
    }
}
