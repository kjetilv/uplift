package com.github.kjetilv.uplift.hash;

import static com.github.kjetilv.uplift.hash.HashBuilder.forInputStream;
import static com.github.kjetilv.uplift.hash.StrUtils.denormalize;
import static com.github.kjetilv.uplift.util.Bytes.bytesToLong;
import static java.util.Objects.requireNonNull;

import module java.base;

import com.github.kjetilv.uplift.hash.Hash.H128;
import com.github.kjetilv.uplift.hash.Hash.H256;
import com.github.kjetilv.uplift.hash.HashKind.K128;
import com.github.kjetilv.uplift.hash.HashKind.K256;

public final class HashIo {

    public static Hash<K128> readHash128(DataInput input) {
        requireNonNull(input, "input");
        var l1 = readLong(input);
        var l2 = readLong(input);
        return HashKind.K128.of(l1, l2);
    }

    public static Hash<K256> readHash256(DataInput input) {
        requireNonNull(input, "input");
        var l1 = readLong(input);
        var l2 = readLong(input);
        var l3 = readLong(input);
        var l4 = readLong(input);
        return HashKind.K256.of(l1, l2, l3, l4);
    }

    public static <K extends HashKind<K>> List<Hash<K>> readHashes(K kind, DataInput input) {
        return IntStream.range(0, readInt(input))
                .mapToObj(_ -> kind.from(input))
                .toList();
    }

    public static int writeLong(DataOutput output, Long value) {
        try {
            output.writeLong(requireNonNull(value, "value"));
            return 8;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to write " + value, e);
        }
    }

    public static int writeHash128(DataOutput output, Hash<K128> hash) {
        requireNonNull(hash, "hash");
        return writeLong(output, hash.ls()[0]) + writeLong(output, hash.ls()[1]);
    }

    public static int writeHashes128(DataOutput output, List<? extends Hash<K128>> list) {
        var length = writeInt(output, requireNonNull(list, "list").size());
        var data = list.stream().mapToInt(hash -> writeHash128(output, hash)).sum();
        return length + data;
    }

    public static int writeHash256(DataOutput output, Hash<K256> hash) {
        requireNonNull(hash, "hash");
        return writeLong(output, hash.ls()[0])
                + writeLong(output, hash.ls()[1])
                + writeLong(output, hash.ls()[2])
                + writeLong(output, hash.ls()[3]);
    }

    public static Hash<K256> sha(Path path) {
        return hashFile(path, forInputStream(HashKind.K256));
    }

    public static Hash<K128> md5(Path path) {
        return hashFile(path, forInputStream(HashKind.K128));
    }

    @SuppressWarnings("unchecked")
    public static <H extends HashKind<H>> Hash<H> from(byte[] bytes) {
        requireNonNull(bytes, "bytes");
        if (bytes.length == HashKind.K128.byteCount()) {
            return (Hash<H>) new H128(bytesToLong(bytes, 0), bytesToLong(bytes, 8));
        }
        if (bytes.length == HashKind.K256.byteCount()) {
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
    public static <H extends HashKind<H>> Hash<H> from(String digest) {
        var length = requireNonNull(digest, "digest").length();
        var k256Length = HashKind.K256.digestLength();
        if (length >= k256Length) {
            var substring = length == k256Length ? digest : digest.substring(0, k256Length);
            var ls = toLongs(substring, new long[HashKind.K256.longCount()]);
            return (Hash<H>) new H256(ls[0], ls[1], ls[2], ls[3]);
        }
        var k128Length = HashKind.K128.digestLength();
        if (length >= k128Length) {
            var substring = length == k128Length ? digest : digest.substring(0, k128Length);
            var ls = toLongs(substring, new long[HashKind.K128.longCount()]);
            return (Hash<H>) new H128(ls[0], ls[1]);
        }
        var reportedString = digest.substring(0, Math.min(length, 10)) + (length > 10 ? "..." : "");
        throw new IllegalArgumentException("Hash of length " + length + " not recognized: " + reportedString);
    }

    public static int readInt(DataInput input) {
        try {
            return input.readInt();
        } catch (Exception e) {
            throw new IllegalStateException("Could not read count", e);
        }
    }

    public static int writeInt(DataOutput output, int size) {
        try {
            output.writeInt(size);
            return 4;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to write " + size + "tracks", e);
        }
    }

    private HashIo() {}

    private static long readLong(DataInput input) {
        try {
            return input.readLong();
        } catch (Exception e) {
            throw new IllegalStateException("Could not read count", e);
        }
    }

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
}
