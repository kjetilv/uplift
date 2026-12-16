package com.github.kjetilv.uplift.edamame.jmh;

import module java.base;

import com.github.kjetilv.uplift.edamame.LeafHasher;
import com.github.kjetilv.uplift.hash.HashBackend;
import com.github.kjetilv.uplift.hash.HashKind.K128;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OperationsPerInvocation;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;

/// Hashes the [#FIELDS] leaf values of a typical small record, one hash for each value, for each
/// [hash backend][HashBackend]. The score is the time for one value.
///
/// Before the measurement, each backend must give the same hash as [HashBackend#JDK]. [HashBackend#OPENSSL]
/// fails the setup if the library cannot be loaded.
@State(Scope.Thread)
@Fork(value = 3, jvmArgsAppend = "--enable-native-access=ALL-UNNAMED")
@Warmup(iterations = 4, time = 1)
@Measurement(iterations = 6, time = 1)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
public class LeafRecordBenchmark {
    @Param({"JDK", "OPENSSL"})
    public HashBackend backend;

    private LeafHasher<K128> hasher;

    @Setup
    public void setup() {
        FIELDS.forEach(field -> LeafInput.verify(backend, field));
        hasher = LeafInput.hasher(backend);
    }

    @Benchmark
    @OperationsPerInvocation(FIELD_COUNT)
    public void record(Blackhole blackhole) {
        for (var field : FIELDS) {
            blackhole.consume(hasher.hash(field));
        }
    }

    private static final List<Object> FIELDS = List.of(42L, 7, true, (short) 3, (byte) 1, 123L, false, 1024);
    private static final int FIELD_COUNT = 8;
}
