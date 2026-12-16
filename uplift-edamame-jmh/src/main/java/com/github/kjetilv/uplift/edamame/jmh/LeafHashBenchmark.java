package com.github.kjetilv.uplift.edamame.jmh;

import module java.base;

import com.github.kjetilv.uplift.edamame.LeafHasher;
import com.github.kjetilv.uplift.hash.Hash;
import com.github.kjetilv.uplift.hash.HashBackend;
import com.github.kjetilv.uplift.hash.HashKind.K128;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

/// Hashes one leaf value with the [default leaf hasher][LeafHasher#create], for each
/// [hash backend][HashBackend]. Each hash uses a new builder.
///
/// The values in [#value] include values in the caches of the leaf hasher, and values that are not. Run with
/// `-prof gc` to see the allocation for each hash.
///
/// Before the measurement, each backend must give the same hash as [HashBackend#JDK]. [HashBackend#OPENSSL]
/// fails the setup if the library cannot be loaded.
@State(Scope.Thread)
@Fork(value = 3, jvmArgsAppend = "--enable-native-access=ALL-UNNAMED")
@Warmup(iterations = 4, time = 1)
@Measurement(iterations = 6, time = 1)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
public class LeafHashBenchmark {
    @Param({"JDK", "OPENSSL"})
    public HashBackend backend;

    @Param({"smallLong", "largeLong", "smallInt", "largeInt", "short", "byte", "bool", "double", "localDate"})
    public String value;

    private LeafHasher<K128> hasher;
    private Object leaf;

    @Setup
    public void setup() {
        leaf = LeafInput.leaf(value);
        LeafInput.verify(backend, leaf);
        hasher = LeafInput.hasher(backend);
    }

    @Benchmark
    public Hash<K128> leaf() {
        return hasher.hash(leaf);
    }
}
