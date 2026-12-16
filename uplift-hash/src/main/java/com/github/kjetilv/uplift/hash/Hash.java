package com.github.kjetilv.uplift.hash;

import static com.github.kjetilv.uplift.hash.HashBuilder.forInputStream;
import static com.github.kjetilv.uplift.hash.HashKind.K128;
import static com.github.kjetilv.uplift.hash.HashKind.K256;
import static com.github.kjetilv.uplift.hash.StrUtils.denormalize;
import static com.github.kjetilv.uplift.hash.StrUtils.normalize;
import static com.github.kjetilv.uplift.hash.StrUtils.par;
import static com.github.kjetilv.uplift.util.Bytes.bytesToLong;
import static java.nio.charset.StandardCharsets.US_ASCII;
import static java.util.Objects.requireNonNull;

import module java.base;

import com.github.kjetilv.uplift.util.Bytes;

/// A hash, of a certain [kind][HashKind].  Can be created with [128 bits][K128#of(long, long)] or
/// [256 bits][K256#of(long, long, long, long)].
///
/// Instances can provide a [digest][#digest()], which is a compact string representation.
/// These can be parsed back to hash instances with other [factory methods][Hash#from(String)],
public sealed interface Hash<H extends HashKind<H>> extends Comparable<Hash<H>> {
    static Hash<K256> sha(Path path) {
        return hashFile(path, forInputStream(K256));
    }

    static Hash<K128> md5(Path path) {
        return hashFile(path, forInputStream(K128));
    }

    @SuppressWarnings("unchecked")
    static <H extends HashKind<H>> Hash<H> from(byte[] bytes) {
        requireNonNull(bytes, "bytes");
        if (bytes.length == K128.byteCount()) {
            return (Hash<H>) new H128(bytesToLong(bytes, 0), bytesToLong(bytes, 8));
        }
        if (bytes.length == K256.byteCount()) {
            return (Hash<H>) new H256(
                    bytesToLong(bytes, 0), bytesToLong(bytes, 8), bytesToLong(bytes, 16), bytesToLong(bytes, 24));
        }
        throw new IllegalStateException("Byte size for hash not recognized: " + bytes.length + " bytes");
    }

    /// Parse a digest
    ///
    /// @param digest Digest
    /// @return Hash
    /// @throws IllegalArgumentException If the digest was not valid
    @SuppressWarnings("unchecked")
    static <H extends HashKind<H>> Hash<H> from(String digest) {
        var length = requireNonNull(digest, "digest").length();
        var k256Length = K256.digestLength();
        if (length >= k256Length) {
            var substring = length == k256Length ? digest : digest.substring(0, k256Length);
            var ls = toLongs(substring, new long[K256.longCount()]);
            return (Hash<H>) new H256(ls[0], ls[1], ls[2], ls[3]);
        }
        var k128Length = K128.digestLength();
        if (length >= k128Length) {
            var substring = length == k128Length ? digest : digest.substring(0, k128Length);
            var ls = toLongs(substring, new long[K128.longCount()]);
            return (Hash<H>) new H128(ls[0], ls[1]);
        }
        var reportedString = digest.substring(0, Math.min(length, 10)) + (length > 10 ? "..." : "");
        throw new IllegalArgumentException("Hash of length " + length + " not recognized: " + reportedString);
    }

    static <H extends HashKind<H>> String toShortHashString(List<Hash<H>> hashes) {
        return hashes.stream().map(Hash::toShortString).collect(Collectors.joining("—"));
    }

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

    private static <H extends HashKind<H>> Hash<H> hashFile(Path path, HashBuilder<InputStream, H> builder) {
        try (var stream = new BufferedInputStream(Files.newInputStream(path))) {
            return builder.hash(stream).build();
        } catch (Exception e) {
            throw new RuntimeException("Failed to open " + path, e);
        }
    }

    private static long[] toLongs(String raw, long[] ls) {
        try {
            var digest = denormalize(raw);
            var decoded = Base64.getDecoder().decode(digest);
            for (var l = 0; l < ls.length; l++) {
                ls[l] = bytesToLong(decoded, l * 8);
            }
            return ls;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to parse " + raw, e);
        }
    }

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
