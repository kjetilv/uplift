package com.github.kjetilv.uplift.jmh;

import module java.base;

import com.github.kjetilv.uplift.json.Json;
import com.github.kjetilv.uplift.json.io.TokenResolver;
import com.github.kjetilv.uplift.json.io.objects.ObjectTokens;
import com.github.kjetilv.uplift.json.io.pull.DefaultPullParser;
import com.github.kjetilv.uplift.json.io.pull.PullParser;
import com.github.kjetilv.uplift.json.rw.RW;
import com.github.kjetilv.uplift.json.rw.json.JsonFromObject;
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
import org.openjdk.jmh.infra.Blackhole;

/// Converts maps to records, with [JsonFromObject] and with [ObjectTokens] and the pull parser.
///
/// * `tweets*`: All tweets in `48.jsonl`. Nested, with many fields, and some that [Tweet] does not have
/// * `trade*`: One flat [Trade] with six fields
@State(Scope.Benchmark)
@Fork(2)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
public class MapToRecordBenchmark {
    private List<Map<String, Object>> tweets;
    private Map<String, Object> trade;

    @Setup
    public void setup() {
        this.tweets = BenchmarkData.lines(BenchmarkData.TWEET_LINES, Integer.MAX_VALUE).stream()
                .map(line -> Json.Io.byteArrays().map(line))
                .toList();
        this.trade = new LinkedHashMap<>();
        trade.put("id", 1234L);
        trade.put("symbol", "ABC");
        trade.put("description", "Some description");
        trade.put("quantity", 100L);
        trade.put("price", new BigDecimal("12.75"));
        trade.put("settled", true);
        verify();
    }

    @Benchmark
    public void tweetsFromMap(Blackhole blackhole) {
        for (var tweet : tweets) {
            blackhole.consume(fromMap(tweet, TweetRW.INSTANCE));
        }
    }

    @Benchmark
    public void tweetsObjectTokens(Blackhole blackhole) {
        for (var tweet : tweets) {
            blackhole.consume(objectTokens(tweet, TweetRW.INSTANCE));
        }
    }

    @Benchmark
    public Trade tradeFromMap() {
        return fromMap(trade, TradeRW.INSTANCE);
    }

    @Benchmark
    public Trade tradeObjectTokens() {
        return objectTokens(trade, TradeRW.INSTANCE);
    }

    /// Fails the trial if the two ways do not give equal records
    private void verify() {
        Stream.concat(
                        tweets.stream()
                                .map(tweet -> Map.entry(
                                        fromMap(tweet, TweetRW.INSTANCE), objectTokens(tweet, TweetRW.INSTANCE))),
                        Stream.of(Map.entry(tradeFromMap(), tradeObjectTokens())))
                .filter(records -> !records.getKey().equals(records.getValue()))
                .findFirst()
                .ifPresent(records -> {
                    throw new IllegalStateException("Not equal: " + records);
                });
    }

    private static final PullParser PULL_PARSER = new DefaultPullParser();

    private static <R extends Record> R fromMap(Map<?, ?> map, RW<R> rw) {
        var reference = new AtomicReference<R>();
        new JsonFromObject(rw.callbacks(reference::set)).accept(map);
        return reference.get();
    }

    private static <R extends Record> R objectTokens(Map<?, ?> map, RW<R> rw) {
        var reference = new AtomicReference<R>();
        var callbacks = rw.callbacks(reference::set);
        PULL_PARSER.pull(new ObjectTokens(map, TokenResolver.orDefault(callbacks)), callbacks);
        return reference.get();
    }
}
