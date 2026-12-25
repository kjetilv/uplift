package com.github.kjetilv.uplift.json.samplegen.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import module java.base;

import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.rw.CsvRW;
import com.github.kjetilv.uplift.json.samplegen.test.CsvNestedRow.Address;
import com.github.kjetilv.uplift.json.samplegen.test.CsvNestedRow.Person;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/// The methods of [CsvRW] that take a [CsvFormat], for each source and output
class CsvFormatRecordsTest {

    @TempDir
    Path tempDir;

    @Test
    void exactText() {
        assertThat(RW.csvString(ROWS, CsvFormat.SEMICOLON)).isEqualTo("""
            id;name;street;zip_code;note
            1;Arthur;"Cottington; West Country";1234;a,b
            2;;;;"say ""hi""\"
            3;Ford	P.;Betelgeuse;;""
            """);
        assertThat(RW.csvString(ROWS, CsvFormat.TAB)).contains("\"Ford\tP.\"\tBetelgeuse\t\t\"\"\n");
        assertThat(RW.csvString(ROWS, CsvFormat.COMMA)).isEqualTo(RW.csvString(ROWS));
    }

    @Test
    void writersAndReadersAgree() throws IOException {
        for (var format : List.of(CsvFormat.COMMA, CsvFormat.SEMICOLON, CsvFormat.TAB, new CsvFormat('|'))) {
            var string = RW.csvString(ROWS, format);
            var bytes = string.getBytes(UTF_8);
            var file = tempDir.resolve("rows.csv");

            var stream = new ByteArrayOutputStream();
            try (var writer = RW.csvWriter(stream, format)) {
                writer.write(ROWS);
            }
            assertThat(stream.toByteArray()).as("stream").isEqualTo(bytes);

            var channel = new ByteArrayOutputStream();
            try (var writer = RW.csvWriter(Channels.newChannel(channel), format)) {
                writer.write(ROWS);
            }
            assertThat(channel.toByteArray()).as("channel").isEqualTo(bytes);

            try (var writer = RW.csvWriter(file, format)) {
                writer.write(ROWS);
            }
            assertThat(Files.readAllBytes(file)).as("file").isEqualTo(bytes);

            assertThat(read(set -> RW.csvReader(format).read(string, set))).isEqualTo(ROWS);
            assertThat(read(set -> RW.csvChunkedReader(format).read(string, set)))
                    .isEqualTo(ROWS);
            assertThat(read(set -> RW.csvBytesReader(format).read(bytes, set))).isEqualTo(ROWS);
            assertThat(read(set -> RW.csvStreamReader(format).read(new ByteArrayInputStream(bytes), set)))
                    .isEqualTo(ROWS);
            assertThat(read(set -> RW.csvChannelReader(bytes.length, format).read(channel(bytes), set)))
                    .isEqualTo(ROWS);
            assertThat(read(set -> RW.csvFileReader(format).read(file, set))).isEqualTo(ROWS);

            assertThat(RW.csvStream(bytes, format)).containsExactlyElementsOf(ROWS);
            assertThat(RW.csvStream(new ByteArrayInputStream(bytes), format)).containsExactlyElementsOf(ROWS);
            assertThat(RW.csvStream(channel(bytes), bytes.length, format)).containsExactlyElementsOf(ROWS);
            try (var rows = RW.csvStream(file, format)) {
                assertThat(rows).containsExactlyElementsOf(ROWS);
            }
        }
    }

    @Test
    void fileOptionsAreUsed() throws IOException {
        var file = Files.writeString(tempDir.resolve("old.csv"), "#\n");

        try (var writer = RW.csvWriter(file, CsvFormat.SEMICOLON, StandardOpenOption.APPEND)) {
            writer.write(ROWS);
        }

        assertThat(Files.readString(file)).isEqualTo("#\n" + RW.csvString(ROWS, CsvFormat.SEMICOLON));
    }

    @Test
    void nullFormatMeansComma() throws IOException {
        var csv = RW.csvString(ROWS);
        var file = tempDir.resolve("rows.csv");

        assertThat(RW.csvString(ROWS, null)).isEqualTo(csv);
        try (var writer = RW.csvWriter(file, (CsvFormat) null)) {
            writer.write(ROWS);
        }
        assertThat(Files.readString(file)).isEqualTo(csv);
        assertThat(read(set -> RW.csvReader(null).read(csv, set))).isEqualTo(ROWS);
        assertThat(read(set -> RW.csvFileReader(null).read(file, set))).isEqualTo(ROWS);
        assertThat(RW.csvStream(csv.getBytes(UTF_8), null)).containsExactlyElementsOf(ROWS);
    }

    private static final CsvRW<CsvNestedRow> RW = CsvNestedRowRW.INSTANCE;

    private static final List<CsvNestedRow> ROWS = List.of(
            new CsvNestedRow(1, new Person("Arthur", new Address("Cottington; West Country", 1234)), "a,b"),
            new CsvNestedRow(2, null, "say \"hi\""),
            new CsvNestedRow(3, new Person("Ford\tP.", new Address("Betelgeuse", null)), ""));

    private static List<CsvNestedRow> read(Consumer<Consumer<CsvNestedRow>> reader) {
        var rows = new ArrayList<CsvNestedRow>();
        reader.accept(rows::add);
        return rows;
    }

    private static ReadableByteChannel channel(byte[] bytes) {
        return Channels.newChannel(new ByteArrayInputStream(bytes));
    }
}
