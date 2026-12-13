package com.github.kjetilv.uplift.jmh;

import module java.base;

import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.json.Json;
import com.github.kjetilv.uplift.json.mame.MemoizingJsonSessions;
import org.openjdk.jmh.annotations.*;

/// Parses one large document with much repetition inside it: as a plain parse, and with a new caching
/// session for each parse.
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Fork(1)
@Warmup(iterations = 3, time = 5)
@Measurement(iterations = 5, time = 5)
public class MameDocumentBenchmark {

    @Param({"plain", "K128", "K256"})
    public String mode;

    private byte[] document;

    @Setup
    public void setup() {
        document = MameDocument.bytes(LINES);
    }

    @Benchmark
    public Object parse() {
        var in = new ByteArrayInputStream(document);
        return switch (mode) {
            case "plain" -> Json.instance().read(in);
            case "K128" -> parse(MemoizingJsonSessions.create(HashKind.K128), in);
            case "K256" -> parse(MemoizingJsonSessions.create(HashKind.K256), in);
            default -> throw new IllegalArgumentException("Unknown mode: " + mode);
        };
    }

    private static final int LINES = 10_000;

    private static Object parse(com.github.kjetilv.uplift.json.JsonSession session, InputStream in) {
        var reference = new AtomicReference<>();
        Json.instance().parse(in, session.callbacks(reference::set));
        return reference.get();
    }
}
