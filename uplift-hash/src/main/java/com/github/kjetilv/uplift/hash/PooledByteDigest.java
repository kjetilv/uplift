package com.github.kjetilv.uplift.hash;

import module java.base;

import com.github.kjetilv.uplift.util.Bytes;

/// Digests bytes with a [DigestEngine]. Not thread-safe: belongs to one hash builder.
///
/// Engines are not trivial to create. They are taken from a shared [pool][EnginePool] when the first bytes arrive,
/// and returned when the hash is built.
///
/// @param <H> Hash kind
final class PooledByteDigest<H extends HashKind<H>> implements ByteDigest<H> {

    private final H kind;

    private final EnginePool pool;

    private DigestEngine engine;

    PooledByteDigest(H kind, EnginePool pool) {
        this.kind = Objects.requireNonNull(kind, "kind");
        this.pool = Objects.requireNonNull(pool, "pool");
    }

    @Override
    public H kind() {
        return kind;
    }

    @Override
    public void digest(Bytes bs) {
        currentEngine().update(bs.bytes(), bs.offset(), bs.length());
    }

    @Override
    public void digest(ByteBuffer bytes) {
        currentEngine().update(bytes);
    }

    /// Completes the current digest and returns the engine to the pool. If the engine fails, it is dropped.
    ///
    /// @return Hash of current digest, or the blank hash if nothing was digested
    @Override
    public Hash<H> get() {
        if (engine == null) {
            return kind.blank();
        }
        var current = engine;
        engine = null;
        var bytes = current.finish();
        pool.release(current);
        return Hash.from(bytes);
    }

    private DigestEngine currentEngine() {
        if (engine == null) {
            engine = pool.acquire();
        }
        return engine;
    }

    @Override
    public String toString() {
        return getClass().getName() + "[" + kind + "]";
    }
}
