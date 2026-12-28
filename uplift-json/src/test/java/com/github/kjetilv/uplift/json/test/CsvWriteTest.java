package com.github.kjetilv.uplift.json.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import module java.base;

import com.github.kjetilv.uplift.json.Csv;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/// [com.github.kjetilv.uplift.json.CsvIo#write(Object, Object)] writes plain values, so that `list`, `lists` and
/// `maps` read back equal values, when the values have the types that the reader gives. Each round trip goes
/// through every output type.
class CsvWriteTest {

    @TempDir
    private Path tempDir;

    @Test
    void stringsThatLookLikeOtherTypesAreQuoted() {
        var row = List.<Object>of("42", "true", "false", "-0", "1e3", "2.5E-2", "", "007", "TRUE", "null", "1.", "x");

        assertThat(text(row))
                .isEqualTo("\"42\",\"true\",\"false\",\"-0\",\"1e3\",\"2.5E-2\",\"\",007,TRUE,null,1.,x\n");
        assertThat(list(row)).isEqualTo(row);
    }

    @Test
    void valuesKeepTheirTypes() {
        var row = Arrays.<Object>asList(
                "abc",
                null,
                true,
                false,
                42L,
                -7L,
                new BigInteger("9223372036854775808"),
                new BigDecimal("12.50"),
                new BigDecimal("2.5E-2"),
                "a,b",
                "say \"hi\"",
                "two\nlines");

        assertThat(list(row)).isEqualTo(row);
    }

    /// The reader gives [Long], [BigInteger] and [BigDecimal]. Other number types come back as one of these.
    @Test
    void otherNumberTypesComeBackAsReaderTypes() {
        var row = List.<Object>of(1, (short) 2, 1.5d, 2.5f, new BigDecimal("7"));

        assertThat(text(row)).isEqualTo("1,2,1.5,2.5,7\n");
        assertThat(list(row)).containsExactly(1L, 2L, new BigDecimal("1.5"), new BigDecimal("2.5"), 7L);
    }

    @Test
    void listsHaveNoHeader() {
        var rows = List.of(
                Arrays.<Object>asList("a", 1L), Arrays.<Object>asList("b", 2L, true), Arrays.asList(null, null));

        assertThat(text(rows)).isEqualTo("a,1\nb,2,true\n,\n");
        assertThat(lists(rows)).isEqualTo(rows);
    }

    @Test
    void firstMapGivesTheHeader() {
        var maps = List.of(
                map("id", 1L, "name", "Arthur", "price", new BigDecimal("12.50")),
                map("id", 2L, "name", null, "price", null),
                map("id", 3L, "name", "Ford, P.", "price", 7L));

        assertThat(text(maps)).isEqualTo("id,name,price\n1,Arthur,12.50\n2,,\n3,\"Ford, P.\",7\n");
        assertThat(maps(maps)).isEqualTo(maps);
    }

    @Test
    void laterMapsUseTheHeaderOrder() {
        var maps = List.of(map("a", 1L, "b", 2L), map("b", 4L, "a", 3L));

        assertThat(text(maps)).isEqualTo("a,b\n1,2\n3,4\n");
    }

    @Test
    void missingKeyGivesEmptyCell() {
        var maps = List.of(map("a", 1L, "b", 2L), map("b", 4L));

        assertThat(text(maps)).isEqualTo("a,b\n1,2\n,4\n");
        assertThat(maps(maps)).containsExactly(map("a", 1L, "b", 2L), map("a", null, "b", 4L));
    }

    @Test
    void keyNotInHeaderFails() {
        var maps = List.of(map("a", 1L), map("a", 2L, "b", 3L));

        assertThatThrownBy(() -> text(maps))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Element 1")
                .hasMessageContaining("[b]");
    }

    @Test
    void headerNamesAreQuotedOnlyForCsv() {
        var maps = List.of(map("1", "a", "true", "b", "x,y", "c"));

        assertThat(text(maps)).isEqualTo("1,true,\"x,y\"\na,b,c\n");
        assertThat(maps(maps)).isEqualTo(maps);
    }

    @Test
    void byteOrderMarkIsQuoted() {
        var row = List.<Object>of("\uFEFFx", "y");

        assertThat(text(row)).isEqualTo("\"\uFEFFx\",y\n");
        assertThat(list(row)).isEqualTo(row);
    }

    @Test
    void emptyIterableWritesNothing() {
        var out = new StringBuilder();

        assertThat(Csv.Io.strings().write(List.of(), out)).isZero();
        assertThat(out).isEmpty();
    }

    @Test
    void wrongShapesFail() {
        assertThatThrownBy(() -> text("a,b")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> text(List.of(map("a", 1L), List.of(2L))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Element 1 is not a map");
        assertThatThrownBy(() -> text(List.of(List.of(1L), map("a", 2L))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Element 1 is not a list");
        assertThatThrownBy(() -> text(List.of(Map.of())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no keys");
        assertThatThrownBy(() -> text(List.of(List.of(List.of(1L)))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no CSV form");
        assertThatThrownBy(() -> text(List.of(Instant.EPOCH))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void returnsLengthOfWhatItWrote() {
        var row = List.<Object>of("æøå", 1L);
        var expected = "æøå,1\n";

        var sb = new StringBuilder("prefix");
        assertThat(Csv.Io.strings().write(row, sb)).isEqualTo(expected.length());
        assertThat(sb.toString()).isEqualTo("prefix" + expected);

        var out = new ByteArrayOutputStream();
        out.writeBytes("prefix".getBytes(UTF_8));
        assertThat(Csv.Io.byteArrays().write(row, out)).isEqualTo(expected.getBytes(UTF_8).length);
        assertThat(out.toString(UTF_8)).isEqualTo("prefix" + expected);
    }

    @Test
    void byteBufferOverflowRestoresPosition() {
        var buffer = ByteBuffer.allocate(8);
        buffer.put((byte) '#');

        assertThatThrownBy(() -> Csv.Io.byteBuffers().write(List.of("a".repeat(100)), buffer))
                .hasRootCauseInstanceOf(BufferOverflowException.class);
        assertThat(buffer.position()).isEqualTo(1);
    }

    @Test
    void charBufferWritesFromPosition() {
        var buffer = CharBuffer.allocate(64);
        buffer.put('#');

        var length = Csv.Io.charArrays().write(List.of("æ", 1L), buffer);

        assertThat(length).isEqualTo(4);
        assertThat(buffer.position()).isEqualTo(5);
        assertThat(buffer.flip().toString()).isEqualTo("#æ,1\n");
    }

    @Test
    void charBufferOverflowLeavesBufferUnchanged() {
        var buffer = CharBuffer.allocate(8);
        buffer.put('#');

        assertThatThrownBy(() -> Csv.Io.charArrays().write(List.of("a".repeat(100)), buffer))
                .isInstanceOf(BufferOverflowException.class);
        assertThat(buffer.position()).isEqualTo(1);
        assertThat(buffer.array()[1]).isEqualTo('\0');
    }

    @Test
    void charBufferWithoutArray() {
        var buffer = ByteBuffer.allocateDirect(64).asCharBuffer();

        var length = Csv.Io.charArrays().write(List.of("a", 1L), buffer);

        assertThat(length).isEqualTo(4);
        assertThat(buffer.flip().toString()).isEqualTo("a,1\n");
    }

    @Test
    void channelRoundTrip() throws IOException {
        var file = tempDir.resolve("channel.csv");
        var maps = List.of(map("id", 1L, "name", "Arthur"), map("id", 2L, "name", "Ford"));

        try (var out = FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.WRITE)) {
            assertThat(Csv.Io.channels().write(maps, out)).isEqualTo(Files.size(file));
        }
        try (var in = FileChannel.open(file, StandardOpenOption.READ)) {
            assertThat(Csv.Io.channels().maps(in).toList()).isEqualTo(maps);
        }
    }

    /// The channel takes a part of the bytes in each write
    @Test
    void channelWritesAreBufferedAndComplete() {
        var rows = IntStream.range(0, 1000)
                .mapToObj(i -> List.<Object>of("row " + i, (long) i, "æ, \"€\" 😀"))
                .toList();
        var expected = text(rows).getBytes(UTF_8);
        var out = new ByteArrayOutputStream();
        var writes = new AtomicInteger();
        var channel = new WritableByteChannel() {
            @Override
            public int write(ByteBuffer source) {
                writes.incrementAndGet();
                var bytes = new byte[Math.min(5000, source.remaining())];
                source.get(bytes);
                out.writeBytes(bytes);
                return bytes.length;
            }

            @Override
            public boolean isOpen() {
                return true;
            }

            @Override
            public void close() {
                throw new AssertionError("Channel is not closed by the writer");
            }
        };

        assertThat(Csv.Io.channels().write(rows, channel)).isEqualTo(expected.length);
        assertThat(out.toByteArray()).isEqualTo(expected);
        assertThat(writes.get()).isLessThan(20);
    }

    @Test
    void nonBlockingChannelIsRejected() throws IOException {
        var pipe = Pipe.open();
        try (var source = pipe.source()) {
            source.configureBlocking(false);

            assertThatThrownBy(() -> Csv.Io.channels().lists(source))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("blocking");
        }
    }

    @Test
    void pathIsTruncated() throws IOException {
        var file = Files.writeString(tempDir.resolve("old.csv"), "x".repeat(1000));

        var length = Csv.Io.paths().write(List.of("a", 1L), file);

        assertThat(Files.readString(file)).isEqualTo("a,1\n");
        assertThat(length).isEqualTo(4);
    }

    @Test
    void longCellsCrossTheBuffer() {
        var row = List.<Object>of("x".repeat(20_000), "y\"".repeat(5_000), "æ".repeat(10_000));

        assertThat(list(row)).isEqualTo(row);
    }

    private List<Object> list(List<?> row) {
        return sameFromAll(row, Csv.Io.byteArrays()::list);
    }

    private List<List<Object>> lists(List<?> rows) {
        return sameFromAll(rows, bytes -> Csv.Io.byteArrays().lists(bytes).toList());
    }

    private List<Map<String, Object>> maps(List<?> maps) {
        return sameFromAll(maps, bytes -> Csv.Io.byteArrays().maps(bytes).toList());
    }

    private static String text(Object object) {
        var out = new StringBuilder();
        Csv.Io.strings().write(object, out);
        return out.toString();
    }

    /// Writes with each output type, checks that all give the same bytes, and reads them back
    @SuppressWarnings("resource") // Arena.ofAuto() rejects close()
    private <T> T sameFromAll(Object object, Function<byte[], T> reader) {
        var expected = text(object).getBytes(UTF_8);

        var bytes = new ByteArrayOutputStream();
        Csv.Io.byteArrays().write(object, bytes);
        assertThat(bytes.toByteArray()).describedAs("byte array").isEqualTo(expected);

        var stream = new ByteArrayOutputStream();
        Csv.Io.streams().write(object, stream);
        assertThat(stream.toByteArray()).describedAs("stream").isEqualTo(expected);

        var buffer = ByteBuffer.allocateDirect(expected.length + 16);
        Csv.Io.byteBuffers().write(object, buffer);
        assertThat(toArray(buffer.flip())).describedAs("buffer").isEqualTo(expected);

        var segment = Arena.ofAuto().allocate(expected.length + 16);
        var length = Csv.Io.memorySegments().write(object, segment);
        assertThat(segment.asSlice(0, length).toArray(ValueLayout.JAVA_BYTE))
                .describedAs("segment")
                .isEqualTo(expected);

        var file = tempDir.resolve("data-" + System.nanoTime() + ".csv");
        Csv.Io.paths().write(object, file);
        try {
            assertThat(Files.readAllBytes(file)).describedAs("file").isEqualTo(expected);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        var channelOut = new ByteArrayOutputStream();
        Csv.Io.channels().write(object, Channels.newChannel(channelOut));
        assertThat(channelOut.toByteArray()).describedAs("channel").isEqualTo(expected);

        var expectedText = new String(expected, UTF_8);
        var charBuffer = CharBuffer.allocate(expectedText.length() + 16);
        var charLength = Csv.Io.charArrays().write(object, charBuffer);
        assertThat(charLength).describedAs("char buffer length").isEqualTo(expectedText.length());
        assertThat(charBuffer.flip().toString()).describedAs("char buffer").isEqualTo(expectedText);

        return reader.apply(expected);
    }

    private static byte[] toArray(ByteBuffer buffer) {
        var bytes = new byte[buffer.remaining()];
        buffer.get(bytes);
        return bytes;
    }

    private static Map<String, Object> map(Object... keysAndValues) {
        var map = new LinkedHashMap<String, Object>();
        for (var i = 0; i < keysAndValues.length; i += 2) {
            map.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return map;
    }
}
