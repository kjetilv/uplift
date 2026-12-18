package com.github.kjetilv.uplift.flogs.jmh;

import module java.base;

import com.github.kjetilv.uplift.flogs.LogEntry;
import com.github.kjetilv.uplift.flogs.LogFormatter;
import com.github.kjetilv.uplift.flogs.LogLevel;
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

/// Measures the formatting of one log entry on the caller thread. No I/O.
///
/// * [#format]: the full line from [LogFormatter#DEFAULT], with two parameters and a context.
/// * [#formatThrowable]: the same line with a stack trace.
@State(Scope.Thread)
@Fork(1)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
public class FormatBenchmark {
    private LogEntry entry;
    private LogEntry throwableEntry;
    private Instant time;

    @Setup
    public void setup() {
        time = Instant.parse("2026-12-17T10:15:30.123456789Z");
        entry = entry(new Object[] {"user-42", 1234});
        throwableEntry = entry(new Object[] {"user-42", 1234, new IllegalStateException("boom")});
    }

    @Benchmark
    public String format() {
        return LogFormatter.DEFAULT.format(entry);
    }

    @Benchmark
    public String formatThrowable() {
        return LogFormatter.DEFAULT.format(throwableEntry);
    }

    private LogEntry entry(Object[] args) {
        var throwable = args[args.length - 1] instanceof Throwable t ? t : null;
        return new LogEntry(
                time,
                "c.g.k.u.flogs.jmh.FormatBenchmark",
                "FormatBenchmark",
                LogLevel.INFO,
                "Handled request for {} in {} ms",
                throwable,
                args,
                throwable != null,
                1L,
                "main",
                false,
                Map.of("req", "r-0001"));
    }
}
