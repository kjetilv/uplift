package com.github.kjetilv.uplift.hash;

import module java.base;

import com.github.kjetilv.uplift.util.Bytes;

/// Hash builder over a [ByteDigest]. Not thread-safe: use one builder per thread at a time.
///
/// @param byteDigest Digest
record DirectHashBuilder<H extends HashKind<H>>(ByteDigest<H> byteDigest) implements HashBuilder<Bytes, H> {

    DirectHashBuilder {
        Objects.requireNonNull(byteDigest, "byteDigest");
    }

    @Override
    public HashBuilder<Bytes, H> hash(List<Bytes> items) {
        items.forEach(byteDigest::digest);
        return this;
    }

    @Override
    public HashBuilder<Bytes, H> hash(Stream<Bytes> items) {
        items.forEach(byteDigest::digest);
        return this;
    }

    @Override
    public H kind() {
        return byteDigest.kind();
    }

    @Override
    public HashBuilder<Bytes, H> hash(Bytes item) {
        byteDigest.digest(item);
        return this;
    }

    @Override
    public Hash<H> build() {
        return byteDigest.get();
    }

    @Override
    public <R> HashBuilder<R, H> map(Function<R, Bytes> transform) {
        return new DigestiveHashBuilder<>(byteDigest, transform.andThen(Stream::of));
    }

    @Override
    public <R> HashBuilder<R, H> flatMap(Function<R, Stream<Bytes>> transform) {
        return new DigestiveHashBuilder<>(byteDigest, transform);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + byteDigest + "]";
    }
}
