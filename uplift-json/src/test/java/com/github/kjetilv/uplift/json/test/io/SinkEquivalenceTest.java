package com.github.kjetilv.uplift.json.test.io;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import module java.base;

import com.github.kjetilv.uplift.json.io.FieldEvents;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.io.Sinks;
import com.github.kjetilv.uplift.json.io.sink.StreamSink;
import com.github.kjetilv.uplift.json.rw.json.JsonFieldEvents;
import org.junit.jupiter.api.Test;

/// The stream sink encodes directly into a buffer. Its output must equal the string sink's output, encoded
/// with [String#getBytes(Charset)], including where characters cross the buffer boundary.
class SinkEquivalenceTest {
    @Test
    void writesSameAsStringSink() {
        values().forEach(value -> {
            var expected = toString(sink -> sink.write(value));
            assertThat(toBytes(UTF_8, sink -> sink.write(value))).isEqualTo(expected.getBytes(UTF_8));
            assertThat(toBytes(ISO_8859_1, sink -> sink.write(value))).isEqualTo(expected.getBytes(ISO_8859_1));
        });
    }

    @Test
    void writesFieldsSameAsStringSink() {
        values().forEach(value -> {
            var expected = toString(sink -> fields(sink, value));
            assertThat(toBytes(UTF_8, sink -> fields(sink, value))).isEqualTo(expected.getBytes(UTF_8));
            assertThat(toBytes(ISO_8859_1, sink -> fields(sink, value))).isEqualTo(expected.getBytes(ISO_8859_1));
        });
    }

    /// Short field names are encoded once and kept by the stream sink. Names with equal content but another
    /// identity, names that need escapes, and more names than the cache has slots must all be written
    /// correctly, also when written again.
    @Test
    void writesKeptFieldsSameAsStringSink() {
        var names = Stream.concat(
                        Stream.of("a", "æ", "😀", "q\"uote", "back\\slash", "new\nline", "\u0001", "x".repeat(64)),
                        IntStream.range(0, 5000).mapToObj(i -> "field" + i))
                .toList();
        var copies = names.stream().map(String::new).toList();
        Consumer<Sink> writer = sink -> {
            FieldEvents events = new JsonFieldEvents(sink);
            for (var i = 0; i < names.size(); i++) {
                events.string(names.get(i), "v").string(copies.get(i), "w").string(names.get(i), "v");
            }
            events.done();
        };
        var expected = toString(writer).getBytes(UTF_8);
        assertThat(toBytes(UTF_8, writer)).isEqualTo(expected);
        assertThat(toBytes(UTF_8, writer)).isEqualTo(expected);
    }

    /// CSV cells are encoded with buffers that are reused from cell to cell. Cells of different lengths, one after the
    /// other, must not leave content from the cell before. The lengths put each char at each offset around the end of
    /// the buffer, and around the end of the chunk of chars.
    @Test
    void writesCsvCellsSameAsStringSink() {
        var samples = List.of("", "æ", "€", "😀", "\uD83D", "\uDE00", "\"", "\"\"😀\"", ",\n", "€\"æ");
        for (var bufferSize : List.of(192, 512, 8192)) {
            var lengths = IntStream.concat(
                            IntStream.of(0, 1, 32, 33, 509, 510, 511, 512, 513),
                            IntStream.rangeClosed(bufferSize - 6, bufferSize + 6))
                    .boxed()
                    .toList();
            for (var sample : samples) {
                Consumer<Sink> cells = sink -> lengths.forEach(length -> {
                    sink.acceptCsv("a".repeat(length) + sample + "b", ',');
                    sink.acceptCsv(sample, ',');
                });
                assertThat(toBytes(bufferSize, cells))
                        .as("buffer %d, sample `%s`", bufferSize, sample)
                        .isEqualTo(toString(cells).getBytes(UTF_8));
            }
            // Each cell alone, so that it starts at the start of the buffer
            lengths.forEach(length -> samples.forEach(sample -> {
                Consumer<Sink> cell = sink -> sink.acceptCsv("a".repeat(length) + sample + "b".repeat(40), ',');
                assertThat(toBytes(bufferSize, cell))
                        .as("buffer %d, length %d, sample `%s`", bufferSize, length, sample)
                        .isEqualTo(toString(cell).getBytes(UTF_8));
            }));
        }
    }

    @Test
    void csvCellsOfManyBuffersAreTheSame() {
        Consumer<Sink> cells = sink ->
                List.of("æ", "€", "😀", "\"", "a\"😀").forEach(sample -> sink.acceptCsv(sample.repeat(10_000), ','));

        for (var bufferSize : List.of(192, 193, 512, 8192)) {
            assertThat(toBytes(bufferSize, cells)).isEqualTo(toString(cells).getBytes(UTF_8));
        }
    }

    @Test
    void bufferSizeLimitsTheNumberOfWrites() {
        var writes = new ArrayList<Integer>();
        var out = new OutputStream() {
            @Override
            public void write(int b) {
                writes.add(1);
            }

            @Override
            public void write(byte[] bytes, int offset, int length) {
                writes.add(length);
            }
        };

        try (var sink = new StreamSink(out, UTF_8, 1000)) {
            IntStream.range(0, 25).forEach(_ -> sink.acceptCsv("x".repeat(100), ','));
            assertThat(sink.length()).isEqualTo(2500);
        }

        assertThat(writes).containsExactly(1000, 1000, 500);
    }

    @Test
    void tooSmallBufferIsRejected() {
        assertThatThrownBy(() -> new StreamSink(new ByteArrayOutputStream(), UTF_8, 191))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("191");
    }

    /// Strings with every kind of char, placed at every offset around the buffer boundary, and at the offsets
    /// around the length limit for short strings
    @SuppressWarnings("UnnecessaryUnicodeEscape")
    private static Stream<Object> values() {
        var samples = List.of(
                "😀",
                "æ",
                "€",
                "\uD800",
                "\uDC00",
                "x\uD83D",
                "\"",
                "\\",
                "\n",
                "\u0001",
                "\u001f",
                "\u007f",
                "\u0122\u015c\u010a",
                "\t\"\\\r\u0000");
        var strings = IntStream.concat(IntStream.rangeClosed(0, 40), IntStream.rangeClosed(490, 530))
                .boxed()
                .flatMap(padding -> samples.stream().map(sample -> "a".repeat(padding) + sample + "b"));
        var others = Stream.of(
                Long.MIN_VALUE,
                Long.MAX_VALUE,
                0L,
                -1,
                (short) -7,
                (byte) 127,
                1.5e-7,
                List.of("æ".repeat(2000), "😀".repeat(1000)));
        return Stream.concat(strings, others);
    }

    private static void fields(Sink sink, Object value) {
        FieldEvents events = new JsonFieldEvents(sink);
        switch (value) {
            case String string -> events.string(string, string).string("k", string);
            case Number number -> events.number("n", number).numberArray("ns", List.of(number, number));
            case List<?> list ->
                events.stringArray("ss", list.stream().map(String::valueOf).toList());
            default -> throw new IllegalArgumentException(String.valueOf(value));
        }
        events.done();
    }

    private static String toString(Consumer<Sink> writer) {
        var sb = new StringBuilder();
        try (var sink = Sinks.string(sb)) {
            writer.accept(sink);
        }
        return sb.toString();
    }

    private static byte[] toBytes(int bufferSize, Consumer<Sink> writer) {
        var out = new ByteArrayOutputStream();
        try (var sink = new StreamSink(out, UTF_8, bufferSize)) {
            writer.accept(sink);
        }
        return out.toByteArray();
    }

    private static byte[] toBytes(Charset charset, Consumer<Sink> writer) {
        var out = new ByteArrayOutputStream();
        try (var sink = Sinks.stream(out, charset)) {
            writer.accept(sink);
        }
        return out.toByteArray();
    }
}
