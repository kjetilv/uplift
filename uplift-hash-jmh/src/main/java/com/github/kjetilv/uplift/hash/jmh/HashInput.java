package com.github.kjetilv.uplift.hash.jmh;

import static com.github.kjetilv.uplift.hash.HashBackend.JDK;

import module java.base;

import com.github.kjetilv.uplift.hash.HashBackend;
import com.github.kjetilv.uplift.hash.HashBuilder;
import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.util.Bytes;

/// Builders and input data for the hash benchmarks
final class HashInput {

    /// @param kind    `K128` or `K256`
    /// @param backend Backend
    /// @return A new builder for bytes
    static HashBuilder<Bytes, ?> builder(String kind, HashBackend backend) {
        return switch (kind) {
            case "K128" -> HashBuilder.forKind(HashKind.K128, backend);
            case "K256" -> HashBuilder.forKind(HashKind.K256, backend);
            default -> throw new IllegalArgumentException("Unknown hash kind: " + kind);
        };
    }

    /// @param size Number of bytes
    /// @return Random bytes, the same for each run
    static Bytes data(int size) {
        var bytes = new byte[size];
        new Random(size).nextBytes(bytes);
        return Bytes.from(bytes);
    }

    /// @param data      Data
    /// @param chunkSize Chunk size
    /// @return Slices of the data, each `chunkSize` bytes or less
    static Bytes[] chunks(Bytes data, int chunkSize) {
        return IntStream.iterate(0, offset -> offset < data.length(), offset -> offset + chunkSize)
                .mapToObj(offset ->
                        new Bytes(data.bytes(), data.offset() + offset, Math.min(chunkSize, data.length() - offset)))
                .toArray(Bytes[]::new);
    }

    /// Makes sure the backend loads, and gives the same hash as the JDK backend.
    ///
    /// @throws IllegalStateException If the backend cannot be used, or gives a different hash
    static void verify(String kind, HashBackend backend, Bytes data) {
        var effective = backend.effective();
        var expected = builder(kind, JDK).hash(data).build();
        var actual = builder(kind, backend).hash(data).build();
        if (!expected.equals(actual)) {
            throw new IllegalStateException(
                    backend + " (" + effective + ") gives " + actual + ", " + JDK + " gives " + expected);
        }
    }

    private HashInput() {}
}
