package com.github.kjetilv.uplift.flogs.jmh;

import module java.base;

import com.github.kjetilv.uplift.flogs.Flogs;
import com.github.kjetilv.uplift.flogs.LogLevel;
import com.github.kjetilv.uplift.flogs.Logger;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

/// Measures the full log call on the caller thread, with a printer that does no I/O.
///
/// * [#enabled]: an INFO call at level INFO. Creates the entry, formats it and gives the line to the printer.
/// * [#disabled]: a DEBUG call at level INFO. Shows the cost of the level check.
///
/// Flogs can be initialized only once in a JVM. Each benchmark runs in its own fork, so each fork initializes
/// flogs with the printer of this class.
@State(Scope.Benchmark)
@Fork(1)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
public class LogBenchmark {
    private Logger logger;

    @Setup
    public void setup() {
        Flogs.initialize(LogLevel.INFO, (Consumer<String>) line -> sink = line);
        logger = Flogs.get(LogBenchmark.class);
        logger.log(LogLevel.INFO, "Setup");
        if (sink == null) {
            throw new IllegalStateException("Flogs was initialized before the benchmark, with another printer");
        }
    }

    @Benchmark
    public void enabled() {
        logger.log(LogLevel.INFO, "Handled request for {} in {} ms", "user-42", 1234);
    }

    @Benchmark
    public void disabled() {
        logger.log(LogLevel.DEBUG, "Handled request for {} in {} ms", "user-42", 1234);
    }

    /// The last line. Volatile, so the JIT cannot remove the formatting.
    @SuppressWarnings("unused")
    private static volatile String sink;
}
