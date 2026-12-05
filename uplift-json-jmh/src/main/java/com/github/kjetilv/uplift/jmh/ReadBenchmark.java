package com.github.kjetilv.uplift.jmh;

import module java.base;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.github.kjetilv.uplift.json.JsonReader;
import com.github.kjetilv.uplift.json.JsonWriter;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Warmup;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static java.nio.charset.StandardCharsets.UTF_8;

@Fork
@Warmup(iterations = 1, time = 10)
@Measurement(iterations = 1, time = 10)
public class ReadBenchmark {

    public static final ObjectMapper objectMapper = JsonMapper.builder()
        .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
        .changeDefaultPropertyInclusion(value ->
            value
                .withValueInclusion(JsonInclude.Include.NON_DEFAULT)
                .withContentInclusion(JsonInclude.Include.NON_DEFAULT))
        .build();

    static void main() {
        IO.println("OK");

        List<String> lines;
        try {
            lines = Files.readAllLines(PATH_L, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to read " + PATH_L, e);
        }

        var initTime = Instant.now();
        IO.println(TweetRW.INSTANCE.callbacks() + " in " + Duration.between(initTime, Instant.now())
            .toMillis());

        var longAdder = new LongAdder();
        doUplift(lines, longAdder, 4);
        doJackson(lines, longAdder, 4);

        IO.println("Warmed up");
        System.gc();

        var jacksonNow = Instant.now();

        doJackson(lines, longAdder, 1);
        var jacksonTime = Duration.between(jacksonNow, Instant.now()).truncatedTo(ChronoUnit.MILLIS);
        IO.println("Jackson: " + longAdder + ":" + jacksonTime);

        var upliftNow = Instant.now();
        doUplift(lines, longAdder, 1);
        var upliftTime = Duration.between(upliftNow, Instant.now()).truncatedTo(ChronoUnit.MILLIS);
        IO.println("Uplift:" + longAdder + ": " + upliftTime);
        System.gc();

        var perc = perc(jacksonTime, upliftTime);
        IO.println("Jackson spent " + perc + "% of the time uplift did");
        var perc2 = perc(upliftTime, upliftTime.plus(jacksonTime));
        IO.println("Uplift spent " + perc2 + "% of the total " + upliftTime.plus(jacksonTime));
    }

    @Benchmark
    public Tweet readTweetUplift() {
        return bReader.read(data);
    }

    @Benchmark
    public Tweet readTweetJakcson() throws IOException {
        return objectMapper.readValue(data, Tweet.class);
    }

    private static final URL RESOURCE = Objects.requireNonNull(
        Thread.currentThread().getContextClassLoader().getResource("48.json"), "resource");

    private static final URL RESOURCE_L = Objects.requireNonNull(
        Thread.currentThread().getContextClassLoader().getResource("48.jsonl"), "resource");

    private static final Path PATH_L = Paths.get(RESOURCE_L.getPath());

    private static final byte[] data;

    private static final JsonReader<String, Tweet> reader;

    private static final JsonReader<byte[], Tweet> bReader;

    private static final int X = 50_000;

    private static JsonWriter<String, Tweet, StringBuilder> writer;

    static {
        try (
            var out = new ByteArrayOutputStream()
        ) {
            try (var inputStream = RESOURCE.openStream()) {
                inputStream.transferTo(out);
            }
            data = out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        try (
            var out = new ByteArrayOutputStream()
        ) {
            try (var inputStream = RESOURCE_L.openStream()) {
                inputStream.transferTo(out);
            }
            var stream = Arrays.stream(out.toString(UTF_8)
                    .split("\n"))
                .toList();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        bReader = TweetRW.INSTANCE.bytesReader();
        reader = TweetRW.INSTANCE.stringReader();
        writer = TweetRW.INSTANCE.stringWriter();
    }

    private static void doUplift(List<String> lines, LongAdder longAdder, int split) {
        for (var i = 0; i < X / split; i++) {
            for (var line : lines) {
                var tweet = reader.read(line);
                longAdder.add(tweet == null ? 0 : 1);
                var string = writer.write(tweet);
                longAdder.add(string == null ? 0 : 1);
            }
        }
    }

    private static void doJackson(List<String> lines, LongAdder longAdder, int split) {
        try {
            for (var i = 0; i < X / split; i++) {
                for (var line : lines) {
                    var tweet = objectMapper.readValue(line, Tweet.class);
                    longAdder.add(tweet == null ? 0 : 1);
                    var string = objectMapper.writeValueAsString(line);
                    longAdder.add(string == null ? 0 : 1);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static String perc(Duration par, Duration total) {
        return BigDecimal.valueOf(par.toMillis() * 100.0 / total.toMillis())
            .setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
