package com.github.kjetilv.uplift.json.samplegen.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.kjetilv.uplift.json.ReadException;
import com.github.kjetilv.uplift.json.records.RecordReader;
import com.github.kjetilv.uplift.json.rw.CsvRW;
import com.github.kjetilv.uplift.json.rw.JsonRW;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.channels.Channels;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CsvRecordReaderTest {
    @TempDir
    private Path tempDir;

    @Test
    void typedColumns() {
        var rows = read("""
            id,code,active
            1,01234,true
            2,abc,false
            """);

        assertThat(rows).containsExactly(new CsvRow(1, "01234", true), new CsvRow(2, "abc", false));
    }

    @Test
    void emptyCellDoesNotKeepValueFromPreviousRow() {
        var rows = read("""
            id,code,active
            1,abc,true
            2,,false
            """);

        assertThat(rows).containsExactly(new CsvRow(1, "abc", true), new CsvRow(2, null, false));
    }

    @Test
    void columnsMatchHeaderNamesAndUnknownColumnsAreSkipped() {
        var rows = read("""
            active,unknown,code,id
            true,x,abc,1
            """);

        assertThat(rows).containsExactly(new CsvRow(1, "abc", true));
    }

    @Test
    void lastRowWithoutLineEnd() {
        assertThat(read("id,code,active\n1,abc,true")).containsExactly(new CsvRow(1, "abc", true));
    }

    @Test
    void crLfLineEnds() {
        assertThat(read("id,code,active\r\n1,abc,true\r\n2,def,false\r\n"))
                .containsExactly(new CsvRow(1, "abc", true), new CsvRow(2, "def", false));
    }

    @Test
    void blankLinesAreIgnored() {
        assertThat(read("id,code,active\n\n1,abc,true\n\r\n\n")).containsExactly(new CsvRow(1, "abc", true));
    }

    @Test
    void headerOnlyGivesNoRows() {
        assertThat(read("id,code,active\n")).isEmpty();
        assertThat(read("id,code,active")).isEmpty();
        assertThat(read("")).isEmpty();
    }

    @Test
    void quotedCells() {
        var rows = read("""
            id,code,active
            1,"a,b",true
            2,"say ""hi""\",false
            3,"two
            lines",true
            4,"",false
            """);

        assertThat(rows)
                .containsExactly(
                        new CsvRow(1, "a,b", true),
                        new CsvRow(2, "say \"hi\"", false),
                        new CsvRow(3, "two\nlines", true),
                        new CsvRow(4, "", false));
    }

    @Test
    void signedAndZeroPaddedNumbers() {
        assertThat(read("id,code,active\n007,a,true\n+5,b,true\n-3,c,true\n"))
                .containsExactly(new CsvRow(7, "a", true), new CsvRow(5, "b", true), new CsvRow(-3, "c", true));
    }

    @Test
    void readSingleRow() {
        assertThat(CsvRowRW.INSTANCE.csvReader().read("id,code,active\n1,abc,true\n"))
                .isEqualTo(new CsvRow(1, "abc", true));
    }

    @Test
    void invalidInputFails() {
        assertThatThrownBy(() -> read("id,code,active\n1,abc\n"))
                .isInstanceOf(ReadException.class)
                .hasMessageContaining("Too few cells");
        assertThatThrownBy(() -> read("id,code,active\n1,abc,true,x\n"))
                .isInstanceOf(ReadException.class)
                .hasMessageContaining("Too many cells");
        assertThatThrownBy(() -> read("id,code,active\nx,abc,true\n"))
                .isInstanceOf(ReadException.class)
                .hasMessageContaining("Invalid number");
        assertThatThrownBy(() -> read("id,code,active\n1,abc,yes\n"))
                .isInstanceOf(ReadException.class)
                .hasMessageContaining("Invalid boolean");
        assertThatThrownBy(() -> read("id,code,active\n1,\"abc,true\n"))
                .isInstanceOf(ReadException.class)
                .hasMessageContaining("Unterminated quoted cell");
        assertThatThrownBy(() -> CsvRowRW.INSTANCE.csvReader().read("id,code,active\n1,a,true\n2,b,true\n"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void manyRowsCrossTheWindow() {
        var expected = IntStream.range(0, 2_000)
                .mapToObj(i -> new CsvRow(i, "code \"" + i + "\", long enough to fill windows", i % 2 == 0))
                .toList();
        var csv = expected.stream()
                .map(row -> row.id() + ",\"" + row.code().replace("\"", "\"\"") + "\"," + row.active())
                .collect(Collectors.joining("\r\n", "id,code,active\r\n", "\r\n"));

        assertThat(read(csv)).isEqualTo(expected);
    }

    @Test
    void csvRecordIsNotJsonRecord() {
        assertThat((Object) CsvRowRW.INSTANCE).isInstanceOf(CsvRW.class).isNotInstanceOf(JsonRW.class);
    }

    @Test
    void csvAndJsonRecordReadsCsvAndWritesJson() {
        var rows = new ArrayList<CsvJsonRow>();
        CsvJsonRowRW.INSTANCE.csvReader().read("id,code,active\n1,\"a,b\",true\n", rows::add);

        assertThat(rows).containsExactly(new CsvJsonRow(1, "a,b", true));
        var json =
                CsvJsonRowRW.INSTANCE.jsonStringWriter().write(rows.getFirst()).toString();
        assertThat(CsvJsonRowRW.INSTANCE.jsonStringReader().read(json)).isEqualTo(rows.getFirst());
    }

    @Test
    void csvStreamReadsRowsOnlyWhenAsked() throws IOException {
        var csv = "id,code,active\n1,a,true\n2,b,false\nx,c,true\n";
        var bytes = csv.getBytes(StandardCharsets.UTF_8);
        var file = Files.writeString(tempDir.resolve("rows.csv"), csv);
        var rw = CsvRowRW.INSTANCE;
        Map.<String, Supplier<Stream<CsvRow>>>of(
                        "file", () -> rw.csvStream(file),
                        "bytes", () -> rw.csvStream(bytes),
                        "stream", () -> rw.csvStream(trickle(bytes, 1)),
                        "channel", () -> rw.csvStream(Channels.newChannel(trickle(bytes, 3)), bytes.length))
                .forEach((name, stream) -> {
                    try (var rows = stream.get()) {
                        assertThat(rows.limit(2).toList())
                                .as(name)
                                .containsExactly(new CsvRow(1, "a", true), new CsvRow(2, "b", false));
                    }
                    try (var rows = stream.get()) {
                        assertThatThrownBy(rows::toList)
                                .as(name)
                                .isInstanceOf(ReadException.class)
                                .hasMessageContaining("Invalid number");
                    }
                });
    }

    @Test
    void csvStreamOfMissingFileFails() {
        assertThatThrownBy(() -> CsvRowRW.INSTANCE.csvStream(tempDir.resolve("missing.csv")))
                .isInstanceOf(UncheckedIOException.class)
                .hasMessageContaining("missing.csv");
    }

    @Test
    void csvStreamDoesNotCloseInputStream() {
        var closed = new boolean[1];
        var input = new ByteArrayInputStream("id,code,active\n1,a,true\n".getBytes(StandardCharsets.UTF_8)) {
            @Override
            public void close() {
                closed[0] = true;
            }
        };
        try (var rows = CsvRowRW.INSTANCE.csvStream(input)) {
            assertThat(rows.toList()).containsExactly(new CsvRow(1, "a", true));
        }
        assertThat(closed[0]).isFalse();
    }

    /// Reads with each CSV reader. All readers must give the same rows, or fail with the same message.
    ///
    /// @return Rows from the string reader
    private static List<CsvRow> read(String csv) {
        var bytes = csv.getBytes(StandardCharsets.UTF_8);
        var results = readers(bytes).entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey, entry -> result(entry.getValue()), (a, _) -> a, LinkedHashMap::new));
        var expected = results.get("string");
        results.forEach((name, result) -> assertThat(result).as(name).isEqualTo(expected));
        var rows = new ArrayList<CsvRow>();
        CsvRowRW.INSTANCE.csvReader().read(csv, rows::add);
        return rows;
    }

    private static Map<String, Function<List<CsvRow>, Object>> readers(byte[] bytes) {
        var rw = CsvRowRW.INSTANCE;
        var readers = new LinkedHashMap<String, Function<List<CsvRow>, Object>>();
        readers.put("string", rows -> read(rw.csvReader(), new String(bytes, StandardCharsets.UTF_8), rows));
        readers.put(
                "chunked string", rows -> read(rw.csvChunkedReader(), new String(bytes, StandardCharsets.UTF_8), rows));
        readers.put("bytes", rows -> read(rw.csvBytesReader(), bytes, rows));
        readers.put("stream", rows -> read(rw.csvStreamReader(), new ByteArrayInputStream(bytes), rows));
        readers.put("stream 1 byte", rows -> read(rw.csvStreamReader(), trickle(bytes, 1), rows));
        readers.put("stream 5 bytes", rows -> read(rw.csvStreamReader(), trickle(bytes, 5), rows));
        readers.put(
                "channel",
                rows -> read(rw.csvChannelReader(bytes.length), Channels.newChannel(trickle(bytes, 3)), rows));
        readers.put("file", rows -> withFile(bytes, file -> read(rw.csvFileReader(), file, rows)));
        readers.put("lazy bytes", rows -> read(rw.csvStream(bytes), rows));
        readers.put("lazy stream 1 byte", rows -> read(rw.csvStream(trickle(bytes, 1)), rows));
        readers.put(
                "lazy channel", rows -> read(rw.csvStream(Channels.newChannel(trickle(bytes, 3)), bytes.length), rows));
        readers.put("lazy file", rows -> withFile(bytes, file -> read(rw.csvStream(file), rows)));
        return readers;
    }

    /// Reads the stream, and closes it
    private static Object read(Stream<CsvRow> stream, List<CsvRow> rows) {
        try (stream) {
            stream.forEach(rows::add);
        }
        return rows;
    }

    private static Object withFile(byte[] bytes, Function<Path, Object> action) {
        try {
            var file = Files.createTempFile("csv-reader-test", ".csv");
            try {
                return action.apply(Files.write(file, bytes));
            } finally {
                Files.delete(file);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static <S> Object read(RecordReader<S, CsvRow> reader, S source, List<CsvRow> rows) {
        reader.read(source, rows::add);
        return rows;
    }

    /// @return Rows, or the type and message of the failure
    private static Object result(Function<List<CsvRow>, Object> reader) {
        try {
            return reader.apply(new ArrayList<>());
        } catch (RuntimeException e) {
            return e.getClass().getSimpleName() + ": " + e.getMessage();
        }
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
