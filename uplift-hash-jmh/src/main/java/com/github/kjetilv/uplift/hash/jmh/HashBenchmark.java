package com.github.kjetilv.uplift.hash.jmh;

import module java.base;

import com.github.kjetilv.uplift.hash.Hash;
import com.github.kjetilv.uplift.hash.HashBackend;
import com.github.kjetilv.uplift.hash.HashBuilder;
import com.github.kjetilv.uplift.util.Bytes;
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

/// Compares the [hash backends][HashBackend] on one thread.
///
/// * [#single]: one input of [#size] bytes. Shows the throughput of the digest.
/// * [#chunked]: the same input as chunks of [#CHUNK] bytes. Shows the cost of each update call, which is the
///   normal use when structures are hashed field by field.
/// * [#newBuilder]: a new builder for each hash. Adds the cost to take an engine from the pool and return it.
///
/// Before the measurement, each backend must give the same hash as [HashBackend#JDK]. [HashBackend#OPENSSL]
/// fails the setup if the library cannot be loaded.
@State(Scope.Thread)
@Fork(value = 1, jvmArgsAppend = "--enable-native-access=ALL-UNNAMED")
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
public class HashBenchmark {
    @Param({"JDK", "OPENSSL"})
    public HashBackend backend;

    @Param({"K128", "K256"})
    public String kind;

    @Param({"16", "64", "1024", "65536", "1048576"})
    public int size;

    private Bytes data;
    private Bytes[] chunks;
    private HashBuilder<Bytes, ?> builder;

    @Setup
    public void setup() {
        data = HashInput.data(size);
        chunks = HashInput.chunks(data, CHUNK);
        HashInput.verify(kind, backend, data);
        builder = HashInput.builder(kind, backend);
    }

    @Benchmark
    public Hash<?> single() {
        return builder.hash(data).build();
    }

    @Benchmark
    public Hash<?> chunked() {
        for (var chunk : chunks) {
            builder.hash(chunk);
        }
        return builder.build();
    }

    @Benchmark
    public Hash<?> newBuilder() {
        return HashInput.builder(kind, backend).hash(data).build();
    }

    private static final int CHUNK = 64;
}
