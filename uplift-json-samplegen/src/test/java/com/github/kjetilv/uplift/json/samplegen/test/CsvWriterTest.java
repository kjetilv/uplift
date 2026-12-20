package com.github.kjetilv.uplift.json.samplegen.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.rw.CsvFieldEvents;
import com.github.kjetilv.uplift.json.rw.CsvRW;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.channels.Channels;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CsvWriterTest {
    @SuppressWarnings("PackageVisibleField")
    @TempDir
    Path tempDir;

    @Test
    void exactText() {
        assertThat(RW.csvString(ROWS)).isEqualTo(CSV);
    }

    @Test
    void roundTrip() {
        var rows = new ArrayList<CsvWriteRow>();
        RW.csvReader().read(RW.csvString(ROWS), rows::add);
        assertThat(rows).isEqualTo(ROWS);
    }

    @Test
    void outputsAgree() throws IOException {
        var expected = CSV.getBytes(StandardCharsets.UTF_8);

        var stream = new ByteArrayOutputStream();
        try (var writer = RW.csvWriter(stream)) {
            writer.write(ROWS);
        }
        assertThat(stream.toByteArray()).as("stream").isEqualTo(expected);

        var channelBytes = new ByteArrayOutputStream();
        try (var channel = Channels.newChannel(channelBytes)) {
            try (var writer = RW.csvWriter(channel)) {
                writer.write(ROWS.stream());
            }
            assertThat(channel.isOpen()).as("channel open").isTrue();
        }
        assertThat(channelBytes.toByteArray()).as("channel").isEqualTo(expected);

        var file = tempDir.resolve("rows.csv");
        Files.writeString(file, "old content that is longer than the new content".repeat(100));
        try (var writer = RW.csvWriter(file)) {
            ROWS.forEach(writer);
        }
        assertThat(Files.readAllBytes(file)).as("file").isEqualTo(expected);
    }

    /// The stream, channel and file sinks encode cells themselves. They must give the same bytes as the string
    /// output, also for surrogate pairs, a surrogate without its pair, cells longer than their buffers, and a
    /// surrogate pair across the edge of an encoding chunk.
    @Test
    void sinkEncodingMatchesString() throws IOException {
        var rows = List.of(
                new CsvWriteRow(1, "😀 a \uD83D b \uDE00 c 😀", null, null, null, null),
                new CsvWriteRow(2, "é€😀\",".repeat(300), null, null, null, null),
                new CsvWriteRow(3, "x".repeat(2000) + "\"" + "ø".repeat(700), null, null, '€', null),
                new CsvWriteRow(4, "é".repeat(5000) + "\"" + "€".repeat(4000), null, null, null, null),
                new CsvWriteRow(5, "x".repeat(2047) + "😀" + "y".repeat(2046) + "😀z", null, null, null, null),
                new CsvWriteRow(6, "x".repeat(2047) + "\uD83D" + "y".repeat(100), null, null, null, null));
        var expected = RW.csvString(rows).getBytes(StandardCharsets.UTF_8);

        var stream = new ByteArrayOutputStream();
        try (var writer = RW.csvWriter(stream)) {
            writer.write(rows);
        }
        assertThat(stream.toByteArray()).as("stream").isEqualTo(expected);

        var channel = new ByteArrayOutputStream();
        try (var writer = RW.csvWriter(Channels.newChannel(channel))) {
            writer.write(rows);
        }
        assertThat(channel.toByteArray()).as("channel").isEqualTo(expected);

        var file = tempDir.resolve("encoded.csv");
        try (var writer = RW.csvWriter(file)) {
            writer.write(rows);
        }
        assertThat(Files.readAllBytes(file)).as("file").isEqualTo(expected);

        var read = new ArrayList<CsvWriteRow>();
        RW.csvBytesReader().read(expected, read::add);
        assertThat(read.subList(1, 5)).isEqualTo(rows.subList(1, 5));
        assertThat(read.getFirst().text()).isEqualTo("😀 a ? b ? c 😀");
        assertThat(read.getLast().text()).isEqualTo("x".repeat(2047) + "?" + "y".repeat(100));
    }

    @Test
    void streamIsFlushedButNotClosed() {
        var closed = new boolean[1];
        var stream = new ByteArrayOutputStream() {
            @Override
            public void close() {
                closed[0] = true;
            }
        };
        try (var writer = RW.csvWriter(stream)) {
            writer.write(ROWS);
        }
        assertThat(closed[0]).isFalse();
        assertThat(stream.toString(StandardCharsets.UTF_8)).isEqualTo(CSV);
    }

    @Test
    void fileOptions() throws IOException {
        var file = tempDir.resolve("rows.csv");
        try (var writer = RW.csvWriter(file, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            writer.write(ROWS);
        }
        assertThat(Files.readString(file)).isEqualTo(CSV);
        assertThatThrownBy(() -> RW.csvWriter(file, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE))
                .isInstanceOf(UncheckedIOException.class)
                .hasMessageContaining(file.toString());
    }

    @Test
    void readerCanCopy() {
        var out = new StringBuilder();
        try (var writer = RW.csvWriter(out)) {
            RW.csvStream(CSV.getBytes(StandardCharsets.UTF_8)).forEach(writer);
        }
        assertThat(out).hasToString(CSV);
    }

    @Test
    void noRecordsGiveNoOutput() {
        assertThat(RW.csvString(List.of())).isEmpty();
    }

    @Test
    void appendsToBuilder() {
        var out = new StringBuilder("before\n");
        try (var writer = CsvRowRW.INSTANCE.csvWriter(out)) {
            writer.accept(new CsvRow(1, "a", true));
        }
        assertThat(out).hasToString("before\nid,code,active\n1,a,true\n");
    }

    @Test
    void csvAndJsonRecord() {
        var row = new CsvJsonRow(1, "a,b", true);
        assertThat(CsvJsonRowRW.INSTANCE.csvString(List.of(row))).isEqualTo("id,code,active\n1,\"a,b\",true\n");
        assertThat(CsvJsonRowRW.INSTANCE.stringWriter().write(row).toString())
                .isEqualTo("{\"id\":1,\"code\":\"a,b\",\"active\":true}");
    }

    /// A row with one empty cell is a blank line, and the reader skips blank lines. A null in a one-column record
    /// is lost on the way back. An empty string is quoted, so it is kept.
    @Test
    void oneColumnNullIsLost() {
        var rw = CsvSingleRW.INSTANCE;
        var csv = rw.csvString(List.of(new CsvSingle("a"), new CsvSingle(null), new CsvSingle("")));
        assertThat(csv).isEqualTo("value\na\n\n\"\"\n");
        var rows = new ArrayList<CsvSingle>();
        rw.csvReader().read(csv, rows::add);
        assertThat(rows).containsExactly(new CsvSingle("a"), new CsvSingle(""));
    }

    @Test
    void nestedValuesAreRejected() {
        var events = new CsvFieldEvents(Sink.string(new StringBuilder()));
        assertThatThrownBy(() -> events.numberArray("values", new int[] {1}))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessageContaining("has no form for `values`, it is an array");
        assertThatThrownBy(() -> events.stringArray("names", List.of("a")))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessageContaining("has no form for `names`, it is a list");
    }

    private static final CsvRW<CsvWriteRow> RW = CsvWriteRowRW.INSTANCE;
    /// The first row has only nulls, so the header must not depend on the values
    private static final List<CsvWriteRow> ROWS = List.of(
            new CsvWriteRow(1, null, null, null, null, null),
            new CsvWriteRow(2, "plain", 1.5, true, 'x', CsvKind.PLAIN),
            new CsvWriteRow(3, "", 1.0E10, false, ',', CsvKind.SPECIAL),
            new CsvWriteRow(4, "a,b \"q\" \r\n\\ é 01234", -0.25, null, '"', null),
            new CsvWriteRow(5, "01234", 0.0, true, 'é', CsvKind.PLAIN));
    private static final String CSV = """
        id,text,amount,flag,mark,kind
        1,,,,,
        2,plain,1.5,true,x,PLAIN
        3,"",1.0E10,false,",",SPECIAL
        4,"a,b ""q"" \r
        \\ é 01234",-0.25,,\"""\",
        5,01234,0.0,true,é,PLAIN
        """;
}
