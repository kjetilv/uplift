package com.github.kjetilv.uplift.json.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import module java.base;

import com.github.kjetilv.uplift.json.Csv;
import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.ReadException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/// [CsvFormat] gives the separator for both read and write, for every type in [Csv.Io]
class CsvFormatTest {

    @TempDir
    private Path tempDir;

    @Test
    void readsOnlyItsOwnSeparator() {
        assertThat(Csv.Io.strings(null, CsvFormat.SEMICOLON).lists("""
            a,b;c;"d;e"
            1;2.5;3,14
            """))
                .containsExactly(List.of("a,b", "c", "d;e"), List.of(1L, new BigDecimal("2.5"), "3,14"));
        assertThat(Csv.Io.strings(null, CsvFormat.TAB).list("a,b\tc;d\t\t\"e\tf\""))
                .containsExactly("a,b", "c;d", null, "e\tf");
    }

    @Test
    void quotesOnlyItsOwnSeparator() {
        var out = new StringBuilder();

        Csv.Io.strings(null, CsvFormat.SEMICOLON).write(List.of("a,b", "c;d", "e\tf"), out);

        assertThat(out.toString()).isEqualTo("a,b;\"c;d\";e\tf\n");
    }

    @Test
    void otherSeparatorAfterQuotedCellFails() {
        var csv = Csv.Io.strings(null, CsvFormat.SEMICOLON);

        assertThatThrownBy(() -> csv.list("\"a\",b")).isInstanceOf(ReadException.class);
    }

    /// The lexer tests eight bytes at a time, so each cell length puts the separator at another place in the word
    @Test
    void findsSeparatorAtEachOffset() {
        FORMATS.forEach(CsvFormatTest::findsSeparatorAtEachOffset);
    }

    @Test
    void roundTripsThroughAllTypes() throws IOException {
        for (var format : FORMATS) {
            roundTripsThroughAllTypes(format);
        }
    }

    @Test
    void nullFormatIsShared() {
        assertThat(Csv.Io.strings(null, null)).isSameAs(Csv.Io.strings());
    }

    @Test
    void separatorsThatCannotBeReadBackAreRejected() {
        "\"\r\n+-.0eTæ\u00a0\uFEFF"
                .chars()
                .forEach(separator -> assertThatThrownBy(() -> new CsvFormat((char) separator))
                        .describedAs("code " + separator)
                        .isInstanceOf(IllegalArgumentException.class));
    }

    @SuppressWarnings("resource") // Arena.ofAuto() rejects close()
    private void roundTripsThroughAllTypes(CsvFormat format) throws IOException {
        var maps = List.of(
                map("id", 1L, "a,b;c\td|e", "x,y", "price", new BigDecimal("12.50")),
                map("id", 2L, "a,b;c\td|e", "x;y", "price", null),
                map("id", -3L, "a,b;c\td|e", "x\ty|z \"q\"\n", "price", true),
                map("id", 4L, "a,b;c\td|e", ("long, æ; \t|").repeat(2_000), "price", "42"));

        var text = new StringBuilder();
        Csv.Io.strings(null, format).write(maps, text);
        var bytes = text.toString().getBytes(UTF_8);
        assertThat(text.toString().lines().findFirst().orElseThrow())
                .startsWith("id" + format.separator() + "\"a,b;c\td|e\"" + format.separator() + "price");
        assertThat(Csv.Io.strings(null, format).maps(text.toString()).toList()).isEqualTo(maps);

        var byteArray = new ByteArrayOutputStream();
        Csv.Io.byteArrays(null, format).write(maps, byteArray);
        assertThat(byteArray.toByteArray()).isEqualTo(bytes);
        assertThat(Csv.Io.byteArrays(null, format).maps(bytes).toList()).isEqualTo(maps);

        var stream = new ByteArrayOutputStream();
        Csv.Io.streams(null, format).write(maps, stream);
        assertThat(stream.toByteArray()).isEqualTo(bytes);
        assertThat(Csv.Io.streams(null, format)
                        .maps(new ByteArrayInputStream(bytes))
                        .toList())
                .isEqualTo(maps);

        var buffer = ByteBuffer.allocate(bytes.length);
        Csv.Io.byteBuffers(null, format).write(maps, buffer);
        assertThat(buffer.array()).isEqualTo(bytes);
        assertThat(Csv.Io.byteBuffers(null, format).maps(buffer.flip()).toList())
                .isEqualTo(maps);

        var segment = Arena.ofAuto().allocate(bytes.length);
        Csv.Io.memorySegments(null, format).write(maps, segment);
        assertThat(segment.toArray(ValueLayout.JAVA_BYTE)).isEqualTo(bytes);
        assertThat(Csv.Io.memorySegments(null, format).maps(segment).toList()).isEqualTo(maps);

        var chars = CharBuffer.allocate(text.length());
        Csv.Io.charArrays(null, format).write(maps, chars);
        assertThat(new String(chars.array())).isEqualTo(text.toString());
        assertThat(Csv.Io.charArrays(null, format).maps(chars.array()).toList()).isEqualTo(maps);

        var channel = new ByteArrayOutputStream();
        Csv.Io.channels(null, format).write(maps, Channels.newChannel(channel));
        assertThat(channel.toByteArray()).isEqualTo(bytes);
        assertThat(Csv.Io.channels(null, format)
                        .maps(Channels.newChannel(new ByteArrayInputStream(bytes)))
                        .toList())
                .isEqualTo(maps);

        var file = tempDir.resolve("data.csv");
        Csv.Io.paths(null, format).write(maps, file);
        assertThat(Files.readAllBytes(file)).isEqualTo(bytes);
        try (var rows = Csv.Io.paths(null, format).maps(file)) {
            assertThat(rows.toList()).isEqualTo(maps);
        }
    }

    private static final List<CsvFormat> FORMATS =
            List.of(CsvFormat.COMMA, CsvFormat.SEMICOLON, CsvFormat.TAB, new CsvFormat('|'));

    private static void findsSeparatorAtEachOffset(CsvFormat format) {
        var csv = Csv.Io.strings(null, format);
        for (var length = 1; length < 40; length++) {
            var cells = List.<Object>of("æ" + "x".repeat(length), "y".repeat(length), "z");
            var line = cells.stream().map(String::valueOf).collect(Collectors.joining("" + format.separator()));

            assertThat(csv.list(line)).isEqualTo(cells);
        }
    }

    private static Map<String, Object> map(Object... keysAndValues) {
        return IntStream.range(0, keysAndValues.length / 2)
                .collect(
                        LinkedHashMap::new,
                        (map, i) -> map.put((String) keysAndValues[i * 2], keysAndValues[i * 2 + 1]),
                        Map::putAll);
    }
}
