package com.github.kjetilv.uplift.json.test.io;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import module java.base;

import com.github.kjetilv.uplift.json.Json;
import com.github.kjetilv.uplift.json.io.FieldEvents;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.io.Sinks;
import com.github.kjetilv.uplift.json.io.sink.BufferedByteChannelSink;
import com.github.kjetilv.uplift.json.io.sink.ByteChannelSink;
import com.github.kjetilv.uplift.json.io.sink.ChunkedTransferByteChannelSink;
import com.github.kjetilv.uplift.json.rw.json.JsonFieldEvents;
import org.junit.jupiter.api.Test;

/// The buffered and chunked channel sinks must write all output for any buffer size, including writes larger
/// than the buffer.
class ByteChannelSinksTest {
    @Test
    void bufferedWritesEverything() {
        BUFFER_SIZES.forEach(bufferSize -> VALUES.forEach(value -> assertThat(new String(
                        write(value, channel -> new BufferedByteChannelSink(channel, null, bufferSize)), UTF_8))
                .describedAs("Buffer size %d", bufferSize)
                .isEqualTo(Json.write(value))));
    }

    @Test
    void chunkedWritesEverything() {
        BUFFER_SIZES.forEach(bufferSize -> VALUES.forEach(value -> {
            var chunked = write(value, channel -> new ChunkedTransferByteChannelSink(channel, null, bufferSize));
            assertThat(dechunk(chunked, bufferSize))
                    .describedAs("Buffer size %d", bufferSize)
                    .isEqualTo(Json.write(value));
        }));
    }

    /// A channel can accept only a part of the bytes in each write
    @Test
    void unbufferedWritesEverythingToSlowChannel() {
        VALUES.forEach(value -> {
            var expected = Json.write(value).getBytes(UTF_8);
            var out = new ByteArrayOutputStream();
            try (var sink = new ByteChannelSink(new SlowChannel(out), null)) {
                sink.write(value);
                assertThat(sink.length()).isEqualTo(expected.length);
            }
            assertThat(out.toByteArray()).isEqualTo(expected);
        });
    }

    /// Field names are written from a shared cache for UTF-8. Names with equal content but another identity,
    /// names that need escapes, and names written again must all come out as the string sink writes them.
    @Test
    void writesFieldsSameAsStringSink() {
        var expected = fieldsToString();
        BUFFER_SIZES.forEach(bufferSize -> {
            assertThat(new String(
                            writeFields(channel -> new BufferedByteChannelSink(channel, null, bufferSize)), UTF_8))
                    .describedAs("Buffer size %d", bufferSize)
                    .isEqualTo(expected);
            assertThat(dechunk(
                            writeFields(channel -> new ChunkedTransferByteChannelSink(channel, null, bufferSize)),
                            bufferSize))
                    .describedAs("Buffer size %d", bufferSize)
                    .isEqualTo(expected);
        });
        assertThat(new String(writeFields(channel -> new ByteChannelSink(channel, null)), UTF_8))
                .isEqualTo(expected);
    }

    @Test
    void writesFieldsInOtherCharsets() {
        var expected = fieldsToString().getBytes(ISO_8859_1);
        assertThat(writeFields(channel -> new BufferedByteChannelSink(channel, ISO_8859_1, 64)))
                .isEqualTo(expected);
        assertThat(writeFields(channel -> new ByteChannelSink(channel, ISO_8859_1)))
                .isEqualTo(expected);
    }

    /// CSV cells are encoded straight into the buffer. The lengths put each char at each offset around the end of the
    /// buffer, and around the end of the chunk of 512 chars. The channel takes a few bytes at a time.
    @Test
    void bufferedWritesCsvCellsSameAsStringSink() {
        var samples = List.of("", "æ", "€", "😀", "\uD83D", "\uDE00", "\"", "\"\"😀\"", ",\n", "€\"æ");
        BUFFER_SIZES.forEach(bufferSize -> {
            var lengths = IntStream.concat(
                            IntStream.of(0, 1, 32, 33, 509, 510, 511, 512, 513),
                            IntStream.rangeClosed(Math.max(0, bufferSize - 6), bufferSize + 6))
                    .boxed()
                    .toList();
            samples.forEach(sample -> {
                Consumer<Sink> cells = sink -> lengths.forEach(length -> {
                    sink.acceptCsv("a".repeat(length) + sample + "b", ',');
                    sink.acceptCsv(sample, ',');
                });
                var sb = new StringBuilder();
                try (var sink = Sinks.string(sb)) {
                    cells.accept(sink);
                }
                var expected = sb.toString().getBytes(UTF_8);
                var out = new ByteArrayOutputStream();
                try (var sink = new BufferedByteChannelSink(new SlowChannel(out), null, bufferSize)) {
                    cells.accept(sink);
                    assertThat(sink.length()).isEqualTo(expected.length);
                }
                assertThat(out.toByteArray())
                        .describedAs("Buffer size %d, sample `%s`", bufferSize, sample)
                        .isEqualTo(expected);
            });
        });
    }

    @Test
    void chunkedWritesNoEmptyChunkBeforeTheEnd() {
        var value = Map.of("k", "x".repeat(100));
        var chunked = new String(write(value, channel -> new ChunkedTransferByteChannelSink(channel, null, 10)), UTF_8);
        assertThat(chunked).startsWith("6\r\n{\"k\":\"\r\n");
        assertThat(chunked.indexOf("\r\n0\r\n")).isEqualTo(chunked.length() - "\r\n0\r\n\r\n".length());
    }

    private static final List<Integer> BUFFER_SIZES =
            Stream.concat(IntStream.rangeClosed(0, 40).boxed(), Stream.of(255, 256, 1024, 4095, 4096, 8192))
                    .toList();
    private static final List<Object> VALUES = List.of(
            Map.of(),
            Map.of("k", "v"),
            sequenced(
                    "short",
                    "s",
                    "empty",
                    "",
                    "short multibyte",
                    "æ€😀",
                    "ascii 32",
                    "z".repeat(32),
                    "ascii 33",
                    "z".repeat(33),
                    "ascii then multibyte",
                    "z".repeat(20) + "é",
                    "long",
                    "a".repeat(5000),
                    "multibyte",
                    "æ€😀".repeat(700),
                    "escapes",
                    "\"\\\n\u0001".repeat(300),
                    "list",
                    List.of(1, "two", Long.MIN_VALUE, "x".repeat(300)),
                    "numbers",
                    List.of(0, 9, 10, -1, -10, 1234567890123L, Long.MAX_VALUE, -Long.MAX_VALUE, true, false)));
    private static final List<String> FIELD_NAMES = Stream.concat(
                    Stream.of(
                            "a",
                            "æ",
                            "😀",
                            "q\"uote",
                            "back\\slash",
                            "new\nline",
                            "\u0001",
                            "x".repeat(64),
                            "y".repeat(65)),
                    IntStream.range(0, 300).mapToObj(i -> "field" + i))
            .toList();
    private static final List<String> FIELD_NAME_COPIES =
            FIELD_NAMES.stream().map(String::new).toList();

    private static void fields(Sink sink) {
        FieldEvents events = new JsonFieldEvents(sink);
        for (var i = 0; i < FIELD_NAMES.size(); i++) {
            events.string(FIELD_NAMES.get(i), "v")
                    .number(FIELD_NAME_COPIES.get(i), i)
                    .bool(FIELD_NAMES.get(i), true);
        }
        events.done();
    }

    private static String fieldsToString() {
        var sb = new StringBuilder();
        try (var sink = Sinks.string(sb)) {
            fields(sink);
        }
        return sb.toString();
    }

    private static byte[] writeFields(Function<WritableByteChannel, Sink> sink) {
        var out = new ByteArrayOutputStream();
        try (var channel = Channels.newChannel(out);
                var s = sink.apply(channel)) {
            fields(s);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }

    private static Map<String, Object> sequenced(Object... keysAndValues) {
        var map = new LinkedHashMap<String, Object>();
        for (var i = 0; i < keysAndValues.length; i += 2) {
            map.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return map;
    }

    private static byte[] write(Object value, Function<WritableByteChannel, Sink> toSink) {
        var out = new ByteArrayOutputStream();
        try (var channel = Channels.newChannel(out);
                var sink = toSink.apply(channel)) {
            sink.write(value);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }

    /// Decodes chunked transfer coding, checking the framing: every chunk is non-empty, and the stream ends
    /// with exactly one empty chunk.
    private static String dechunk(byte[] chunked, int bufferSize) {
        var data = new ByteArrayOutputStream();
        var position = 0;
        while (true) {
            var lineEnd = indexOfCrlf(chunked, position);
            assertThat(lineEnd)
                    .describedAs("Chunk header at %d, buffer size %d", position, bufferSize)
                    .isGreaterThan(position);
            var size = Integer.parseInt(new String(chunked, position, lineEnd - position, UTF_8), 16);
            position = lineEnd + 2;
            if (size == 0) {
                assertThat(position + 2)
                        .describedAs("Terminator, buffer size %d", bufferSize)
                        .isEqualTo(chunked.length);
                assertThat(new String(chunked, position, 2, UTF_8)).isEqualTo("\r\n");
                return data.toString(UTF_8);
            }
            data.write(chunked, position, size);
            position += size;
            assertThat(new String(chunked, position, 2, UTF_8))
                    .describedAs("Chunk end at %d, buffer size %d", position, bufferSize)
                    .isEqualTo("\r\n");
            position += 2;
        }
    }

    private static int indexOfCrlf(byte[] bytes, int from) {
        for (var i = from; i < bytes.length - 1; i++) {
            if (bytes[i] == '\r' && bytes[i + 1] == '\n') {
                return i;
            }
        }
        return -1;
    }

    /// Takes at most 100 bytes in each write
    private record SlowChannel(ByteArrayOutputStream out) implements WritableByteChannel {
        @Override
        public int write(ByteBuffer source) {
            var bytes = new byte[Math.min(100, source.remaining())];
            source.get(bytes);
            out.writeBytes(bytes);
            return bytes.length;
        }

        @Override
        public boolean isOpen() {
            return true;
        }

        @Override
        public void close() {}
    }
}
