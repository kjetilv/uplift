package com.github.kjetilv.uplift.edamame.jmh;

import static com.github.kjetilv.uplift.hash.HashBackend.JDK;

import module java.base;

import com.github.kjetilv.uplift.edamame.LeafHasher;
import com.github.kjetilv.uplift.hash.HashBackend;
import com.github.kjetilv.uplift.hash.HashBuilder;
import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.hash.HashKind.K128;

/// Leaf hashers and leaf values for the leaf benchmarks
final class LeafInput {

    /// @param backend Backend
    /// @return A leaf hasher that uses the backend
    static LeafHasher<K128> hasher(HashBackend backend) {
        return LeafHasher.create(HashKind.K128, () -> HashBuilder.forKind(HashKind.K128, backend));
    }

    /// The `small` values are in the caches of the default leaf hasher. The `large` values and `double` are not.
    ///
    /// @param name Name of the value
    /// @return The value
    static Object leaf(String name) {
        return switch (name) {
            case "smallLong" -> 42L;
            case "largeLong" -> 1_000_000_007L;
            case "smallInt" -> 42;
            case "largeInt" -> 1_000_007;
            case "short" -> (short) 42;
            case "byte" -> (byte) 42;
            case "bool" -> true;
            case "double" -> 1.5d;
            case "localDate" -> LocalDate.of(2024, 2, 29);
            default -> throw new IllegalArgumentException("Unknown leaf: " + name);
        };
    }

    /// Makes sure the backend loads, and gives the same hash as the JDK backend.
    ///
    /// @throws IllegalStateException If the backend cannot be used, or gives a different hash
    static void verify(HashBackend backend, Object leaf) {
        var effective = backend.effective();
        var expected = hasher(JDK).hash(leaf);
        var actual = hasher(backend).hash(leaf);
        if (!expected.equals(actual)) {
            throw new IllegalStateException(backend + " (" + effective + ") gives " + actual + " for " + leaf + ", "
                    + JDK + " gives " + expected);
        }
    }

    private LeafInput() {}
}
