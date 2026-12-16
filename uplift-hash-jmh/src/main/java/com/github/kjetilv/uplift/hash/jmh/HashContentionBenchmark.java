package com.github.kjetilv.uplift.hash.jmh;

import module java.base;

import com.github.kjetilv.uplift.hash.Hash;
import com.github.kjetilv.uplift.hash.HashBackend;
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
import org.openjdk.jmh.annotations.Threads;
import org.openjdk.jmh.annotations.Warmup;

/// Compares the [hash backends][HashBackend] when [#THREADS] threads hash at the same time. Each hash uses a new
/// builder, so all threads take engines from the same shared pool.
///
/// Set the thread count with `-t`.
@State(Scope.Thread)
@Threads(HashContentionBenchmark.THREADS)
@Fork(value = 1, jvmArgsAppend = "--enable-native-access=ALL-UNNAMED")
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
public class HashContentionBenchmark {
    @Param({"JDK", "OPENSSL"})
    public HashBackend backend;

    @Param({"K128", "K256"})
    public String kind;

    @Param({"64", "1024"})
    public int size;

    private Bytes data;

    @Setup
    public void setup() {
        data = HashInput.data(size);
        HashInput.verify(kind, backend, data);
    }

    @Benchmark
    public Hash<?> newBuilder() {
        return HashInput.builder(kind, backend).hash(data).build();
    }

    static final int THREADS = 8;
}
