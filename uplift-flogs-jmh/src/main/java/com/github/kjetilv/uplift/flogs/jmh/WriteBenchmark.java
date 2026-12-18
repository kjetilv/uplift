package com.github.kjetilv.uplift.flogs.jmh;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.flogs.LinePrinter;
import com.github.kjetilv.uplift.flogs.LogEntry;
import com.github.kjetilv.uplift.flogs.LogFormatter;
import com.github.kjetilv.uplift.flogs.LogLevel;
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
import org.openjdk.jmh.annotations.TearDown;
import org.openjdk.jmh.annotations.Warmup;

/// Measures how a formatted line gets to a file descriptor. The line is made before the measurement.
///
/// * [#printStream]: a [PrintStream] that flushes on each line, as [System#out] does. This is the path of
///   the old default printer, [IO#println(Object)].
/// * [#singleWrite]: the line and the newline encoded to one byte array, then one write without a buffer.
/// * [#linePrinter]: [LinePrinter], the default printer. One write from a buffer that is used again. Long
///   lines are encoded in windows.
/// * [#buffered]: a 64 KiB buffer that writes only when it is full. This is the upper limit for batching.
///
/// [#target] is `/dev/null` by default. A write to `/dev/null` does not copy the bytes and never waits, so
/// it measures only the system call. Do not use stdout: JMH reads the stdout of the fork and prints it.
///
/// A FIFO with a reader adds the copy into the pipe buffer, and a wait when the buffer is full. In Lambda, an
/// other process also reads stdout. Make the FIFO and start a reader, then give `-p target=/tmp/flogs`:
///
/// ```
/// mkfifo /tmp/flogs
/// while :; do cat /tmp/flogs; done > /dev/null &
/// ```
///
/// The reader must start again after each end of file. At the end of each fork, [#tearDown()] closes all
/// writers, and `cat` stops. If no reader starts again, the next fork waits forever when it opens the FIFO.
///
/// A fast reader such as `cat` seldom fills the buffer. To measure the wait for a slow reader, limit the
/// rate of the reader, for example to 1 MB/s with `pv`:
///
/// ```
/// while :; do pv -q -L 1m /tmp/flogs; done > /dev/null &
/// ```
///
/// Stop the reader with `kill %1` when the benchmark is done. The results are from the local operating
/// system. Its pipes and its scheduling are not the same as in Lambda.
///
/// [#chars] sets which chars the message has, near the start of the line:
///
/// * `ascii`: only ASCII.
/// * `latin1`: `blåbær`. The string is stored as Latin-1, with chars that are not ASCII.
/// * `utf16`: an emoji, outside Latin-1. The string is stored as UTF-16.
///
/// [#shape] is the length of a line with no newline, or a line from [LogFormatter#DEFAULT] with a stack trace:
/// an exception and a cause. The line contains newlines and ends with one, as the formatter makes it.
///
/// * `trace`: [#TRACE_DEPTH] frames for each exception, about 4 KB.
/// * `deepTrace`: [#DEEP_TRACE_DEPTH] frames for each exception, about 20 KB. [PrintStream] writes once for
///   each 8 KiB, so it makes more than one system call for this line. [LinePrinter] makes one.
@State(Scope.Thread)
@Fork(1)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
public class WriteBenchmark {
    // TODO FIFO check, for later:
    //  1. Done (2026-12-18, macOS): the reader loop in the class comment works across forks, with -f 2.
    //  2. Open: with a cat reader on macOS, a 20 KB ascii deepTrace line took 15.6 us with linePrinter (one
    //     write) and 9.4 us with printStream (three 8 KiB writes). With /dev/null, linePrinter was faster.
    //     A possible cause is the small macOS pipe buffer: one large write waits for the reader. Measure on
    //     Linux, which usually has a 64 KiB pipe buffer. If one large write is also slow there, write long
    //     lines in chunks, and keep the lock for all chunks.
    //  3. Compare printStream and linePrinter with a slow reader (pv -L 1m). Find out if the slow reader makes
    //     the write wait, and if a background thread would then help.
    //  4. Compare with a measurement in Lambda: log N lines in a test function, and measure each call.

    @Param("/dev/null")
    public String target;

    @Param({"ascii", "latin1", "utf16"})
    public String chars;

    @Param({"120", "1000", "trace", "deepTrace"})
    public String shape;

    private String line;
    private PrintStream printStream;
    private FileOutputStream direct;
    private FileOutputStream linePrinterOut;
    private LinePrinter linePrinter;
    private BufferedOutputStream buffered;

    @Setup
    public void setup() throws IOException {
        line = switch (shape) {
            case "trace" -> traceLine(TRACE_DEPTH, word(chars));
            case "deepTrace" -> traceLine(DEEP_TRACE_DEPTH, word(chars));
            default -> line(Integer.parseInt(shape), word(chars));
        };
        printStream = new PrintStream(new BufferedOutputStream(new FileOutputStream(target), 8192), true, UTF_8);
        direct = new FileOutputStream(target);
        linePrinterOut = new FileOutputStream(target);
        linePrinter = new LinePrinter(linePrinterOut);
        buffered = new BufferedOutputStream(new FileOutputStream(target), 65536);
    }

    @TearDown
    public void tearDown() throws IOException {
        printStream.close();
        direct.close();
        linePrinterOut.close();
        buffered.close();
    }

    @Benchmark
    public void printStream() {
        printStream.println(line);
    }

    @Benchmark
    public void singleWrite() throws IOException {
        direct.write((line + '\n').getBytes(UTF_8));
    }

    @Benchmark
    public void linePrinter() {
        linePrinter.accept(line);
    }

    @Benchmark
    public void buffered() throws IOException {
        buffered.write((line + '\n').getBytes(UTF_8));
    }

    private static final int TRACE_DEPTH = 15;
    private static final int DEEP_TRACE_DEPTH = 110;

    /// @return A word with chars of this kind, and a space
    private static String word(String chars) {
        return switch (chars) {
            case "ascii" -> "";
            case "latin1" -> "blåbær ";
            case "utf16" -> "🧵 ";
            default -> throw new IllegalArgumentException("Unknown chars: " + chars);
        };
    }

    private static String line(int length, String word) {
        var prefix = "2026-12-17T10:15:30.123Z  INFO c.g.k.u.f.j.WriteBenchmark Handled request " + word;
        return prefix + "x".repeat(Math.max(0, length - prefix.length()));
    }

    private static String traceLine(int depth, String word) {
        var exception = new IllegalStateException("Request failed", fail(depth, "Connection refused"));
        exception.setStackTrace(fail(depth, "trace").getStackTrace());
        return LogFormatter.DEFAULT.format(new LogEntry(
                Instant.parse("2026-12-17T10:15:30.123Z"),
                "c.g.k.u.f.j.WriteBenchmark",
                "WriteBenchmark",
                LogLevel.ERROR,
                "Handled request " + word + "for {}",
                exception,
                new Object[] {"user-42", exception},
                true,
                1L,
                "main",
                false,
                Map.of()));
    }

    /// @return An exception with a stack that is about this deep
    private static Exception fail(int depth, String message) {
        return depth == 0 ? new IOException(message) : fail(depth - 1, message);
    }
}
