package com.github.kjetilv.uplift.jmh;

import module java.base;

import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.json.Csv;
import com.github.kjetilv.uplift.json.CsvIo;
import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.mame.MemoizingJsonSessions;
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

/// Reads CSV into maps with [CsvIo#maps(Object)] for byte arrays, with and without a memoizing [ReadSession].
///
/// The CSV has [#ROWS] rows, picked at random from `distinct` different rows of the [CsvReadBenchmark] data, with
/// 5 words for each description. So with 100 distinct rows, each row repeats about 100 times. With 10,000, about 63%
/// of the rows are different.
///
/// Modes:
///
/// - `plain`: the default session, no memoizing
/// - `K128`, `K256`: a new memoizing session for each read
/// - `K128shared`: one memoizing session for all reads, so every row is already known after the first read
///
/// [#setup()] checks that all modes give the same maps.
@State(Scope.Benchmark)
@Fork(1)
@Warmup(iterations = 3, time = 2)
@Measurement(iterations = 5, time = 2)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
public class CsvMapsBenchmark {

    @Param({"100", "10000"})
    public int distinct;

    @Param({"plain", "K128", "K256", "K128shared"})
    public String mode;

    private byte[] bytes;

    private CsvIo<byte[], ByteArrayOutputStream> shared;

    @Setup
    public void setup() {
        var pool = CsvReadBenchmark.csv(distinct, 5).lines().toList();
        var random = new Random(42);
        var csv = IntStream.range(0, ROWS)
                .mapToObj(_ -> pool.get(1 + random.nextInt(distinct)))
                .collect(Collectors.joining("\n", pool.getFirst() + "\n", "\n"));
        bytes = csv.getBytes(StandardCharsets.UTF_8);
        shared = Csv.Io.byteArrays(MemoizingJsonSessions.create(HashKind.K128));
        var expected = Csv.Io.byteArrays().maps(bytes).toList();
        if (expected.size() != ROWS) {
            throw new IllegalStateException("Expected " + ROWS + " rows, got " + expected.size());
        }
        if (!expected.equals(maps())) {
            throw new IllegalStateException(mode + " gives different maps than plain");
        }
    }

    @Benchmark
    public List<Map<String, Object>> maps() {
        return switch (mode) {
            case "plain" -> Csv.Io.byteArrays().maps(bytes).toList();
            case "K128" ->
                Csv.Io.byteArrays(MemoizingJsonSessions.create(HashKind.K128))
                        .maps(bytes)
                        .toList();
            case "K256" ->
                Csv.Io.byteArrays(MemoizingJsonSessions.create(HashKind.K256))
                        .maps(bytes)
                        .toList();
            case "K128shared" -> shared.maps(bytes).toList();
            default -> throw new IllegalArgumentException("Unknown mode: " + mode);
        };
    }

    private static final int ROWS = 10_000;
}
