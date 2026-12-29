package com.github.kjetilv.uplift.json.gen.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import module java.base;

import org.junit.jupiter.api.Test;

/// `LocalDate`, `LocalDateTime` and `OffsetDateTime` fields have fast paths for the common ISO forms. Every text must
/// give the same value, or the same exception, as the `parse` method of the type.
class DateTimeCompilerTest extends CompilerTestCase {

    @Test
    void localDateSameAsParse() {
        verifySameAsParse("LocalDate", LocalDate::parse, DATES);
    }

    @Test
    void localDateTimeSameAsParse() {
        verifySameAsParse("LocalDateTime", LocalDateTime::parse, DATE_TIMES);
    }

    @Test
    void offsetDateTimeSameAsParse() {
        verifySameAsParse(
                "OffsetDateTime",
                OffsetDateTime::parse,
                Stream.concat(
                                DATE_TIMES.stream()
                                        .flatMap(dateTime -> OFFSETS.stream().map(offset -> dateTime + offset)),
                                Stream.of("2023-01-01", "2023-01-01Z", "2023-01-01T10:00:00ZZ", "+01:00", "Z", ""))
                        .toList());
    }

    private void verifySameAsParse(String type, Function<String, Object> parse, List<String> texts) {
        var session = compiled("public record SingleField(" + type + " value) {}");
        texts.forEach(text -> {
            var json = "{ \"value\": \"" + text + "\" }";
            var expected = catchThrowable(() -> parse.apply(text));
            if (expected == null) {
                assertThat(value(session.read(json))).as(text).isEqualTo(parse.apply(text));
            } else {
                var actual =
                        Stream.iterate(catchThrowable(() -> session.read(json)), Objects::nonNull, Throwable::getCause)
                                .filter(DateTimeParseException.class::isInstance)
                                .findFirst();
                assertThat(actual)
                        .as(text)
                        .hasValueSatisfying(e -> assertThat(e).hasMessage(expected.getMessage()));
            }
        });
    }

    private static Object value(Object record) {
        try {
            return record.getClass().getRecordComponents()[0].getAccessor().invoke(record);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static final List<String> DATES = List.of(
            "2024-01-31",
            "1989-12-11",
            "0000-01-01",
            "9999-12-31",
            "2024-02-29",
            "2023-02-29",
            "2023-02-30",
            "2023-04-31",
            "2023-13-01",
            "2023-00-10",
            "2023-01-00",
            "2023-01-32",
            "2023-1-01",
            "2023-01-1",
            "23-01-01",
            "2023/01/01",
            "2023-01-01T",
            " 2023-01-01",
            "2023-01-01 ",
            "2023-0a-01",
            "2023-01-0x",
            "+2023-01-01",
            "-2023-01-01",
            "+12023-01-01",
            "２０２３-01-01",
            "");

    private static final List<String> DATE_TIMES = List.of(
            "2023-01-01T10:15",
            "2023-01-01T10:15:30",
            "2023-01-01T10:15:30.1",
            "2023-01-01T10:15:30.12",
            "2023-01-01T10:15:30.123",
            "2023-01-01T10:15:30.123456",
            "2023-01-01T10:15:30.123456789",
            "2023-01-01T10:15:30.000000001",
            "2023-01-01T10:15:30.1234567890",
            "2023-01-01T10:15:30.",
            "2023-01-01T00:00",
            "2023-01-01T23:59:59.999999999",
            "2023-01-01T24:00",
            "2023-01-01T25:00",
            "2023-01-01T10:60",
            "2023-01-01T10:15:60",
            "2023-01-01t10:15",
            "2023-01-01 10:15",
            "2023-01-01T1:15",
            "2023-01-01T10:1",
            "2023-01-01T10:15:3",
            "2023-01-01T10-15",
            "2023-01-01T10:15:30,5",
            "2023-01-01T10:15:3x",
            "2023-02-30T10:15",
            "2023-01-01T",
            "2023-01-01T10",
            "2023-01-01",
            "+12023-01-01T10:15",
            "");

    private static final List<String> OFFSETS = List.of(
            "Z",
            "z",
            "+01:00",
            "-05:30",
            "+00:00",
            "-00:00",
            "+18:00",
            "-18:00",
            "+18:01",
            "+19:00",
            "+01",
            "+0100",
            "+01:00:30",
            "+1:00",
            "+01:0x",
            "+01:60",
            " +01:00",
            "");
}
