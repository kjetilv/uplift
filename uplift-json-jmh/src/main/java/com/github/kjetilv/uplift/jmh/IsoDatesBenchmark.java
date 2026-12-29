package com.github.kjetilv.uplift.jmh;

import module java.base;

import com.github.kjetilv.uplift.json.runtime.impl.IsoDates;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OperationsPerInvocation;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;

/// Compares [IsoDates] with the JDK `parse` methods, on [#VALUES] different texts of the common ISO forms. Times are
/// per text.
///
/// - `date`: `yyyy-MM-dd`
/// - `dateTime`: `yyyy-MM-ddTHH:mm`, `yyyy-MM-ddTHH:mm:ss` and `yyyy-MM-ddTHH:mm:ss.f`, with 3, 6 or 9 fraction
///   digits
/// - `offsetDateTime`: the `dateTime` forms, followed by `Z`, `+HH:mm` or `-HH:mm`
///
/// [#setup()] checks that both give the same values.
@State(Scope.Benchmark)
@Fork(2)
@Warmup(iterations = 3, time = 2)
@Measurement(iterations = 5, time = 2)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
public class IsoDatesBenchmark {

    @Param({"date", "dateTime", "offsetDateTime"})
    public String type;

    private String[] texts;

    private Function<String, Object> jdk;

    private Function<String, Object> iso;

    @Setup
    public void setup() {
        var random = new Random(42);
        texts = IntStream.range(0, VALUES).mapToObj(_ -> text(random)).toArray(String[]::new);
        jdk = switch (type) {
            case "date" -> LocalDate::parse;
            case "dateTime" -> LocalDateTime::parse;
            case "offsetDateTime" -> OffsetDateTime::parse;
            default -> throw new IllegalArgumentException("Unknown type: " + type);
        };
        iso = switch (type) {
            case "date" -> IsoDates::localDate;
            case "dateTime" -> IsoDates::localDateTime;
            case "offsetDateTime" -> IsoDates::offsetDateTime;
            default -> throw new IllegalArgumentException("Unknown type: " + type);
        };
        for (var text : texts) {
            if (!jdk.apply(text).equals(iso.apply(text))) {
                throw new IllegalStateException("Different values for " + text);
            }
        }
    }

    @Benchmark
    @OperationsPerInvocation(VALUES)
    public void jdk(Blackhole blackhole) {
        for (var text : texts) {
            blackhole.consume(jdk.apply(text));
        }
    }

    @Benchmark
    @OperationsPerInvocation(VALUES)
    public void isoDates(Blackhole blackhole) {
        for (var text : texts) {
            blackhole.consume(iso.apply(text));
        }
    }

    private static final int VALUES = 1024;

    private static final String[] OFFSETS = {"Z", "+01:00", "-05:30", "+09:00", "-00:00"};

    private String text(Random random) {
        var date = LocalDate.ofEpochDay(random.nextInt(-200_000, 200_000)).toString();
        if (type.equals("date")) {
            return date;
        }
        var time = String.format(Locale.ROOT, "%sT%02d:%02d", date, random.nextInt(24), random.nextInt(60));
        var dateTime = switch (random.nextInt(5)) {
            case 0 -> time;
            case 1 -> time + String.format(Locale.ROOT, ":%02d", random.nextInt(60));
            case 2 -> time + String.format(Locale.ROOT, ":%02d.%03d", random.nextInt(60), random.nextInt(1_000));
            case 3 -> time + String.format(Locale.ROOT, ":%02d.%06d", random.nextInt(60), random.nextInt(1_000_000));
            default ->
                time + String.format(Locale.ROOT, ":%02d.%09d", random.nextInt(60), random.nextInt(1_000_000_000));
        };
        return type.equals("dateTime") ? dateTime : dateTime + OFFSETS[random.nextInt(OFFSETS.length)];
    }
}
