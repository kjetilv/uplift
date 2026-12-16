package com.github.kjetilv.uplift.jmh;

import static com.github.kjetilv.uplift.hash.HashKind.K128;

import module java.base;

import com.github.kjetilv.uplift.json.Json;
import com.github.kjetilv.uplift.json.bytes.ByteArrayIntsBytesSource;
import com.github.kjetilv.uplift.json.callbacks.DefaultJsonSession;
import com.github.kjetilv.uplift.json.mame.MemoizingJsonSessions;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Warmup;
import tools.jackson.databind.ObjectMapper;

/// Parses the JSON lines file from bytes in memory. The file is read and decompressed once, when the class
/// loads, so the benchmarks measure parsing only, not file reads or character decoding.
@SuppressWarnings("MethodMayBeStatic")
@Fork
@Warmup(iterations = 1, time = 10)
@Measurement(iterations = 1, time = 10)
public class MemoizeBenchmark {

    @Benchmark
    public Object readJsonMemoized() {
        var jsonSession = MemoizingJsonSessions.create(K128);
        List<Object> list = new ArrayList<>();
        Json.instance().parseMulti(new ByteArrayIntsBytesSource(DATA), jsonSession.callbacks(list::add));
        return list;
    }

    @Benchmark
    public Object readJsonUnmemoized() {
        List<Object> list = new ArrayList<>();
        Json.instance().parseMulti(new ByteArrayIntsBytesSource(DATA), new DefaultJsonSession().callbacks(list::add));
        return list;
    }

    @Benchmark
    public Object readJsonJackson() {
        try (var values = new ObjectMapper().readerFor(Map.class).readValues(DATA)) {
            return values.readAll();
        }
    }

    private static final byte[] DATA = load("iso_deliverables_metadata.jsonl.gz");

    @SuppressWarnings("SameParameterValue")
    private static byte[] load(String resource) {
        var url = Thread.currentThread().getContextClassLoader().getResource(resource);
        if (url == null) {
            throw new IllegalArgumentException("Could not find resource: " + resource);
        }
        try (var in = new GZIPInputStream(url.openStream())) {
            return in.readAllBytes();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to read resource: " + resource, e);
        }
    }
}
