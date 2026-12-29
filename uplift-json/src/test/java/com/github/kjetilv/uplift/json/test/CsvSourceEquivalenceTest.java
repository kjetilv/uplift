package com.github.kjetilv.uplift.json.test;

import static org.assertj.core.api.Assertions.assertThat;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.io.Token;
import com.github.kjetilv.uplift.json.io.csv.CsvTokens;
import com.github.kjetilv.uplift.json.io.pull.Tokens;
import com.github.kjetilv.uplift.json.io.source.ByteInput;
import org.junit.jupiter.api.Test;

/// All inputs must give the same CSV tokens for the same document, and fail in the same way on invalid
/// documents. Streams that return 1, 2 or 7 bytes per read make every cell, `""` escape and `\r\n` cross a
/// window boundary.
class CsvSourceEquivalenceTest {
    @Test
    void inputsAgreeOnDocuments() {
        documents().forEach(csv -> {
            var bytes = csv.getBytes(StandardCharsets.UTF_8);
            var expected = tokens(() -> CsvTokens.of(bytes, UNTYPED));
            inputs(bytes)
                    .forEach((name, input) -> assertThat(tokens(() -> CsvTokens.of(input.get(), UNTYPED)))
                            .as("%s: %s", name, csv)
                            .isEqualTo(expected));
        });
    }

    @Test
    void quotedCellsAndEmptyCells() {
        var csv = "a,b\n\"x,\"\"y\"\"\",\n\"\",z\n";
        assertThat(tokens(() -> CsvTokens.of(csv.getBytes(StandardCharsets.UTF_8), UNTYPED)))
                .containsExactly(
                        "{",
                        "Field[a]",
                        ":",
                        "Str[x,\"y\"]",
                        ",",
                        "Field[b]",
                        ":",
                        "null",
                        "}",
                        "{",
                        "Field[a]",
                        ":",
                        "Str[]",
                        ",",
                        "Field[b]",
                        ":",
                        "Str[z]",
                        "}");
    }

    @Test
    void longCellsCrossTheWindow() {
        var cell = "x".repeat(20_000);
        var csv = "a,b\n" + cell + ",\"" + cell + "\"\"" + cell + "\"\n";
        var bytes = csv.getBytes(StandardCharsets.UTF_8);
        var expected = List.of(
                "{",
                "Field[a]",
                ":",
                "Str[" + cell + "]",
                ",",
                "Field[b]",
                ":",
                "Str[" + cell + "\"" + cell + "]",
                "}");
        assertThat(tokens(() -> CsvTokens.of(bytes, UNTYPED))).isEqualTo(expected);
        inputs(bytes)
                .forEach((name, input) -> assertThat(tokens(() -> CsvTokens.of(input.get(), UNTYPED)))
                        .as(name)
                        .isEqualTo(expected));
    }

    /// Puts delimiters at every position in an 8-byte word, next to multibyte UTF-8. Scans part of an array, with
    /// delimiters right before and after the part, so that a read outside the part changes the tokens.
    @Test
    void delimitersAtEveryPositionInAWord() {
        var rows = IntStream.range(0, 18)
                .mapToObj(i -> List.of(cell(i), cell(17 - i)))
                .toList();
        var csv = rows.stream()
                .map(row -> String.join(",", row) + (row.getFirst().length() % 2 == 0 ? "\n" : "\r\n"))
                .collect(Collectors.joining("", "a,b\n", ""));
        var expected = rows.stream()
                .flatMap(row -> Stream.of(
                        "{", "Field[a]", ":", value(row.getFirst()), ",", "Field[b]", ":", value(row.getLast()), "}"))
                .toList();
        var bytes = csv.getBytes(StandardCharsets.UTF_8);
        IntStream.range(0, Long.BYTES + 1).forEach(offset -> {
            var padded = new byte[offset + bytes.length + Long.BYTES];
            Arrays.fill(padded, (byte) ',');
            System.arraycopy(bytes, 0, padded, offset, bytes.length);
            assertThat(tokens(() -> CsvTokens.of(padded, offset, bytes.length, UNTYPED)))
                    .as("offset %d", offset)
                    .isEqualTo(expected);
        });
        assertThat(tokens(() -> CsvTokens.of(bytes, UNTYPED))).isEqualTo(expected);
        inputs(bytes)
                .forEach((name, input) -> assertThat(tokens(() -> CsvTokens.of(input.get(), UNTYPED)))
                        .as(name)
                        .isEqualTo(expected));
    }

    /// Puts 2-, 3- and 4-byte characters at each position around the 8 KiB window edge
    @Test
    void multibyteCharactersAtTheWindowEdge() {
        Stream.of("é", "€", "😀")
                .forEach(character -> IntStream.range(8180, 8196).forEach(prefix -> {
                    var cell = "x".repeat(prefix) + character + "y";
                    var csv = "a,b\n" + cell + "," + character + "\n\"" + character + "\"," + cell + "\n";
                    var bytes = csv.getBytes(StandardCharsets.UTF_8);
                    var expected = List.of(
                            "{",
                            "Field[a]",
                            ":",
                            "Str[" + cell + "]",
                            ",",
                            "Field[b]",
                            ":",
                            "Str[" + character + "]",
                            "}",
                            "{",
                            "Field[a]",
                            ":",
                            "Str[" + character + "]",
                            ",",
                            "Field[b]",
                            ":",
                            "Str[" + cell + "]",
                            "}");
                    assertThat(tokens(() -> CsvTokens.of(bytes, UNTYPED))).isEqualTo(expected);
                    inputs(bytes)
                            .forEach((name, input) -> assertThat(tokens(() -> CsvTokens.of(input.get(), UNTYPED)))
                                    .as("%s, %s after %d", name, character, prefix)
                                    .isEqualTo(expected));
                }));
    }

    /// The string input must give the same bytes as [String#getBytes(java.nio.charset.Charset)], also for a
    /// surrogate without its pair, and for every read length
    @Test
    void stringInputMatchesGetBytes() {
        var strings = List.of(
                "",
                "abc",
                "æøå",
                "€uro",
                "a😀b",
                "😀😀😀",
                "\uD83Dx",
                "x\uDE00",
                "x\uD83D",
                "\uDE00\uD83D",
                "\uD83D\uD83D\uDE00",
                "x".repeat(8191) + "😀" + "é".repeat(5000));
        strings.forEach(string -> IntStream.of(1, 2, 3, 5, 8192)
                .forEach(chunk -> assertThat(readAll(ByteInput.of(string), chunk))
                        .as("%d bytes per read: %s", chunk, string.length() > 20 ? string.length() + " chars" : string)
                        .isEqualTo(string.getBytes(StandardCharsets.UTF_8))));
    }
    /// Callbacks without a resolver: all columns are strings
    private static final Callbacks UNTYPED = new Callbacks() {};

    private static byte[] readAll(ByteInput input, int chunk) {
        var out = new ByteArrayOutputStream();
        var buffer = new byte[chunk + 2];
        for (var read = input.read(buffer, 1, chunk); read >= 0; read = input.read(buffer, 1, chunk)) {
            assertThat(read).as("bytes per read").isBetween(1, chunk);
            out.write(buffer, 1, read);
        }
        return out.toByteArray();
    }

    /// @return Cell of this many characters, every third one `é`, which is two bytes in UTF-8
    private static String cell(int length) {
        return IntStream.range(0, length).mapToObj(i -> i % 3 == 0 ? "é" : "x").collect(Collectors.joining());
    }

    private static String value(String cell) {
        return cell.isEmpty() ? "null" : "Str[" + cell + "]";
    }

    private static List<String> documents() {
        return List.of(
                "",
                "\n\n",
                "a,b,c",
                "a,b,c\n",
                "a,b,c\n1,2,3",
                "a,b,c\n1,2,3\n4,5,6\n",
                "a,b,c\r\n1,2,3\r\n4,5,6\r\n",
                "a,b,c\r1,2,3\r",
                "\n\na,b,c\n\n1,2,3\n\r\n\n4,5,6\n\n",
                "﻿a,b\n1,2\n",
                "a,b\n,\n,x\nx,\n",
                "a,b\n\"\",\"\"\n",
                "a,b\n\"x\",\"y\"\n",
                "a,b\n\"x,y\",\"line\nbreak\"\n",
                "a,b\n\"x\"\"\",\"\"\"y\"\n",
                "a,b\n\"\"\"\"\"\",\"a\"\"b\"\"c\"\n",
                "a,b\n\"x\r\ny\",z\r\n",
                "\"a\",\"b \"\"c\"\"\"\n1,2\n",
                "æ,ø\nå,\"é\"\n",
                "a\n1\n2\n",
                "a,b\n1\n",
                "a,b\n1,2,3\n",
                "a,b\n\"x\"y,2\n",
                "a,b\n\"x,2\n",
                "a,b\n1,\"x");
    }

    @SuppressWarnings("resource") // Arena.ofAuto does not support close
    private static Map<String, Supplier<ByteInput>> inputs(byte[] bytes) {
        var inputs = new LinkedHashMap<String, Supplier<ByteInput>>();
        inputs.put("stream", () -> ByteInput.of(new ByteArrayInputStream(bytes)));
        inputs.put("stream 1 byte", () -> ByteInput.of(trickle(bytes, 1)));
        inputs.put("stream 2 bytes", () -> ByteInput.of(trickle(bytes, 2)));
        inputs.put("stream 7 bytes", () -> ByteInput.of(trickle(bytes, 7)));
        inputs.put("string", () -> ByteInput.of(new String(bytes, StandardCharsets.UTF_8)));
        IntStream.of(1, 3, 7)
                .forEach(chunk -> inputs.put(
                        "string " + chunk + " bytes",
                        () -> limited(ByteInput.of(new String(bytes, StandardCharsets.UTF_8)), chunk)));
        inputs.put("channel", () -> ByteInput.of(Channels.newChannel(trickle(bytes, 3)), bytes.length));
        inputs.put(
                "direct buffer",
                () -> ByteInput.of(
                        ByteBuffer.allocateDirect(bytes.length).put(bytes).flip()));
        inputs.put(
                "segment",
                () -> ByteInput.of(Arena.ofAuto().allocate(bytes.length).copyFrom(MemorySegment.ofArray(bytes))));
        return inputs;
    }

    /// @return All tokens, as strings, or the type and message of the failure
    private static List<String> tokens(Supplier<Tokens> supplier) {
        var list = new ArrayList<String>();
        try {
            var tokens = supplier.get();
            while (!tokens.done()) {
                Token token;
                do {
                    token = tokens.next();
                    list.add(token.toString());
                } while (token != Token.END_OBJECT);
            }
            return list;
        } catch (RuntimeException e) {
            list.add(e.getClass().getSimpleName() + ": " + e.getMessage());
            return list;
        }
    }

    private static ByteInput limited(ByteInput input, int chunk) {
        return (dst, offset, length) -> input.read(dst, offset, Math.min(length, chunk));
    }

    private static InputStream trickle(byte[] bytes, int chunk) {
        return new ByteArrayInputStream(bytes) {
            @Override
            public synchronized int read(byte[] b, int off, int len) {
                return super.read(b, off, Math.min(len, chunk));
            }
        };
    }
}
