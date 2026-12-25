package com.github.kjetilv.uplift.hash;

import static com.github.kjetilv.uplift.hash.HashKind.K128;
import static com.github.kjetilv.uplift.hash.HashKind.K256;
import static com.github.kjetilv.uplift.hash.StrUtils.normalize;
import static com.github.kjetilv.uplift.hash.StrUtils.par;
import static java.nio.charset.StandardCharsets.US_ASCII;

import module java.base;

import com.github.kjetilv.uplift.util.Bytes;

/// A hash, of a certain [kind][HashKind].  Can be created with [128 bits][K128#of(long, long)] or
/// [256 bits][K256#of(long, long, long, long)].
///
/// Instances can provide a [digest][#digest()], which is a compact string representation.
/// These can be parsed back to hash instances with other [factory methods][HashIo#from(String)],
public sealed interface Hash<H extends HashKind<H>> extends Comparable<Hash<H>> {
    /// @return Unique string representation
    default String digest() {
        var bytes = Bytes.longsToBytes(ls());
        var base64 = new String(Base64.getEncoder().encode(bytes), US_ASCII);
        return normalize(base64, kind().digestLength());
    }

    default Bytes toBytes() {
        return Bytes.from(bytes());
    }

    /// @return Byte representation of the id
    @SuppressWarnings("NumericCastThatLosesPrecision")
    default byte[] bytes() {
        var ls = ls();
        var bytes = new byte[ls.length * 8];
        for (var l = 0; l < ls.length; l++) {
            for (var i = 0; i < 8; i++) {
                bytes[l * 8 + i] = (byte) (ls[l] >>> 8 * (7 - i));
            }
        }
        return bytes;
    }

    default String toShortString() {
        return par(digest().substring(0, 6));
    }

    default String toLongString() {
        return par(digest());
    }

    @Override
    default int compareTo(Hash<H> o) {
        if (equals(o)) {
            return 0;
        }
        if (o.getClass() == getClass()) {
            return Arrays.compare(ls(), o.ls());
        }
        throw new ClassCastException(this + " is not comparable to " + o);
    }

    default byte byteAt(int index) {
        return bytes()[index];
    }

    default String toStringCustom(int length) {
        if (length < 3) {
            throw new IllegalArgumentException(this + ": Invalid length: " + length + ", should be >= 2");
        }
        if (length > kind().digestLength() + 2) {
            throw new IllegalArgumentException(
                    this + ": Invalid length: " + length + ", should <= " + kind().digestLength() + 2);
        }
        return par(digest().substring(0, length - 2));
    }

    boolean isBlank();

    /// @return Standard Java [UUID][UUID#toString()], or fails if this is not a [128-bit][H128] hash
    /// @throws IllegalStateException if this is not a [128-bit][H128] hash
    UUID asUuid();

    H kind();

    /// The longs
    ///
    /// @return Longs
    long[] ls();

    record H128(long long0, long long1) implements Hash<K128> {
        @Override
        public boolean isBlank() {
            return this == K128.blank() || long0 == 0L && long1 == 0L;
        }

        @Override
        public UUID asUuid() {
            return new UUID(long0, long1);
        }

        @Override
        public K128 kind() {
            return K128;
        }

        @Override
        public long[] ls() {
            return new long[] {long0, long1};
        }

        @Override
        public String toString() {
            return par(digest().substring(0, 8));
        }
    }

    record H256(long long0, long long1, long long2, long long3) implements Hash<K256> {
        @Override
        public boolean isBlank() {
            return this == K256.blank() || long0 == 0L && long1 == 0L && long2 == 0L && long3 == 0L;
        }

        @Override
        public UUID asUuid() {
            throw new IllegalStateException("Not a valid UUID: " + this);
        }

        @Override
        public K256 kind() {
            return K256;
        }

        @Override
        public long[] ls() {
            return new long[] {long0, long1, long2, long3};
        }

        @Override
        public String toString() {
            return par(digest().substring(0, 12));
        }
    }
}
