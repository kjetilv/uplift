package com.github.kjetilv.uplift.json.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.Csv;
import com.github.kjetilv.uplift.json.CsvIo;
import com.github.kjetilv.uplift.json.ReadException;
import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.io.Token;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/// [Csv.Io] reads plain values with JSON types. Each case also reads from every source type, which must give the
/// same result as the string.
class CsvTest {

    @TempDir
    private Path tempDir;

    @Test
    void listHasTypedValues() {
        assertThat(list("""
            abc,"quoted",,"",true,false,TRUE,null,42,-7,0,-0,3.25,-0.5,1e3,2.5E-2
            """))
                .containsExactly(
                        "abc",
                        "quoted",
                        null,
                        "",
                        true,
                        false,
                        "TRUE",
                        "null",
                        42L,
                        -7L,
                        0L,
                        0L,
                        new BigDecimal("3.25"),
                        new BigDecimal("-0.5"),
                        1000L,
                        new BigDecimal("2.5E-2"));
    }

    @Test
    void onlyJsonNumbersAreNumbers() {
        assertThat(list("007,+5,1.,.5,-,1e,1e+,0x10,1_000,12 ,--1,01.5"))
                .containsExactly("007", "+5", "1.", ".5", "-", "1e", "1e+", "0x10", "1_000", "12 ", "--1", "01.5");
    }

    @Test
    void quotedValuesAreStrings() {
        assertThat(list("""
            "42","true","a,b","say ""hi""\","two
            lines"
            """)).containsExactly("42", "true", "a,b", "say \"hi\"", """
                two
                lines\
                """);
    }

    @Test
    void largeNumbers() {
        assertThat(list("9223372036854775807,-9223372036854775808,9223372036854775808,123456789012345678901.5"))
                .containsExactly(
                        Long.MAX_VALUE,
                        Long.MIN_VALUE,
                        new BigInteger("9223372036854775808"),
                        new BigDecimal("123456789012345678901.5"));
    }

    @Test
    void listOfNothingIsEmpty() {
        assertThat(list("")).isEmpty();
        assertThat(list("\n\r\n")).isEmpty();
        assertThat(list("\uFEFF1,2")).containsExactly(1L, 2L);
    }

    @Test
    void listOfMoreLinesFails() {
        assertThatThrownBy(() -> CSV.list("""
            1,2
            3,4
            """))
                .isInstanceOf(ReadException.class)
                .hasMessageContaining("More than one line");
    }

    @Test
    void listsHaveAllLines() {
        assertThat(lists("""
            a,1\r

            b,2,true
            "c"
            ,
            """))
                .containsExactly(
                        Arrays.asList("a", 1L), Arrays.asList("b", 2L, true), List.of("c"), Arrays.asList(null, null));
        assertThat(lists("")).isEmpty();
    }

    @Test
    void mapsUseTheHeader() {
        assertThat(maps("""
            id,name,price,active
            1,Arthur,12.50,true
            2,,,false
            3,"Ford, P.",7,
            """))
                .containsExactly(
                        map("id", 1L, "name", "Arthur", "price", new BigDecimal("12.50"), "active", true),
                        map("id", 2L, "name", null, "price", null, "active", false),
                        map("id", 3L, "name", "Ford, P.", "price", 7L, "active", null));
    }

    @Test
    void mapsKeepHeaderOrder() {
        assertThat(maps("z,a,m\n1,2,3\n").getFirst().keySet()).containsExactly("z", "a", "m");
    }

    @Test
    void headerNamesAreText() {
        assertThat(maps("1,true,\"x\"\na,b,c\n")).containsExactly(map("1", "a", "true", "b", "x", "c"));
    }

    @Test
    void mapsOfHeaderOnlyAreEmpty() {
        assertThat(maps("a,b\n")).isEmpty();
        assertThat(maps("")).isEmpty();
    }

    @Test
    void mapsFailOnWrongCellCount() {
        assertThatThrownBy(() -> CSV.maps("""
            a,b
            1
            """).toList())
                .isInstanceOf(ReadException.class)
                .hasMessageContaining("Too few cells in row");
        assertThatThrownBy(() -> CSV.maps("""
            a,b
            1,2,3
            """).toList())
                .isInstanceOf(ReadException.class)
                .hasMessageContaining("Too many cells in row");
    }

    @Test
    void mapsFailOnRepeatedColumnName() {
        assertThatThrownBy(() -> CSV.maps("""
            a,b,a
            1,2,3
            """))
                .isInstanceOf(ReadException.class)
                .hasMessageContaining("Repeated column name");
    }

    @Test
    void resultsCannotBeChanged() {
        assertThatThrownBy(() -> CSV.list("1,2").add(3L)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> CSV.lists("""
            1
            2
            """).findFirst().orElseThrow().add(3L))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> CSV.maps("""
            a
            1\
            """).findFirst().orElseThrow().put("b", 2L))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void longInputCrossesTheWindow() {
        var line = "x".repeat(20_000) + ",\"" + "y\"\"".repeat(5_000) + "\"," + "1".repeat(30);
        var values = list(line);
        assertThat(values).hasSize(3);
        assertThat(values.get(0)).isEqualTo("x".repeat(20_000));
        assertThat(values.get(1)).isEqualTo("y\"".repeat(5_000));
        assertThat(values.get(2)).isEqualTo(new BigInteger("1".repeat(30)));
    }

    @Test
    void missingFileFails() {
        var path = tempDir.resolve("missing.csv");
        assertThatThrownBy(() -> Csv.Io.paths().lists(path))
                .isInstanceOf(UncheckedIOException.class)
                .hasMessageContaining(path.toString());
    }

    @Test
    void rowsAreReadOnlyWhenAsked() {
        assertThat(CSV.lists("1,2\n3,4\n\"x\"y\n").limit(2)).containsExactly(List.of(1L, 2L), List.of(3L, 4L));
        assertThat(CSV.maps("a,b\n1,2\n3\n").limit(1)).containsExactly(map("a", 1L, "b", 2L));

        var maps = CSV.maps("a,b\n1,2\n3\n").iterator();
        assertThat(maps.next()).isEqualTo(map("a", 1L, "b", 2L));
        assertThatThrownBy(maps::next).isInstanceOf(ReadException.class);
    }

    @Test
    void closingTheStreamClosesTheFile() throws IOException {
        var file = Files.writeString(tempDir.resolve("long.csv"), "a,b\n" + "1,2\n".repeat(100_000));
        for (var rows : List.of(Csv.Io.paths().lists(file), Csv.Io.paths().maps(file))) {
            var iterator = rows.iterator();
            iterator.next();

            rows.close();

            assertThatThrownBy(() -> iterator.forEachRemaining(_ -> {}))
                    .hasRootCauseInstanceOf(ClosedChannelException.class);
        }
    }

    @Test
    void closingTheStreamDoesNotCloseTheInput() {
        var closed = new AtomicBoolean();
        var input = new ByteArrayInputStream("1,2\n".getBytes(StandardCharsets.UTF_8)) {
            @Override
            public void close() {
                closed.set(true);
            }
        };

        try (var rows = Csv.Io.streams().lists(input)) {
            assertThat(rows).containsExactly(List.of(1L, 2L));
        }

        assertThat(closed).isFalse();
    }

    /// Custom callbacks get each line as an array, and [Callbacks#line()] between lines
    @Test
    void parseMultiCallsLineBetweenLines() {
        var events = new ArrayList<String>();
        var callbacks = new Callbacks() {

            @Override
            public Callbacks arrayStarted() {
                events.add("[");
                return this;
            }

            @Override
            public Callbacks number(Token.Number number) {
                events.add(String.valueOf(number.number()));
                return this;
            }

            @Override
            public Callbacks arrayEnded() {
                events.add("]");
                return this;
            }

            @Override
            public Callbacks line() {
                events.add("line");
                return this;
            }
        };
        CSV.parseMulti("1,2\n\n3\n", callbacks);
        assertThat(events).containsExactly("[", "1", "2", "]", "line", "[", "3", "]");
    }

    @Test
    void parseOfNothingReturnsTheCallbacks() {
        var callbacks = new Callbacks() {};
        assertThat(CSV.parse("", callbacks)).isSameAs(callbacks);
        assertThat(CSV.parseMulti("\n", callbacks)).isSameAs(callbacks);
    }

    /// `list`, `lists` and `maps` build their values with the session's callbacks, and return them as the session gives
    /// them
    @Test
    void sessionBuildsTheValues() {
        var built = new ArrayList<>();
        ReadSession session = onDone -> ReadSession.createDefault().callbacks(value -> {
            built.add(value);
            onDone.accept(value);
        });
        var csv = Csv.Io.strings(session);

        var maps = csv.maps("""
            a,b
            1,x
            2,y
            """).toList();
        assertThat(maps).containsExactly(Map.of("a", 1L, "b", "x"), Map.of("a", 2L, "b", "y"));
        assertThat(maps.get(0)).isSameAs(built.get(0));
        assertThat(maps.get(1)).isSameAs(built.get(1));

        built.clear();
        var lists = csv.lists("""
            1,x
            2,y
            """).toList();
        assertThat(lists).containsExactly(List.of(1L, "x"), List.of(2L, "y"));
        assertThat(lists.getFirst()).isSameAs(built.getFirst());

        built.clear();
        var list = csv.list("""
            1,x
            """);
        assertThat(list).containsExactly(1L, "x").isSameAs(built.getFirst());
    }

    @Test
    void nullSessionIsTheDefault() {
        assertThat(Csv.Io.strings(null)).isSameAs(Csv.Io.strings());
        assertThat(Csv.Io.byteArrays(null)).isSameAs(Csv.Io.byteArrays());
        assertThat(Csv.Io.streams(null)).isSameAs(Csv.Io.streams());
        assertThat(Csv.Io.byteBuffers(null)).isSameAs(Csv.Io.byteBuffers());
        assertThat(Csv.Io.memorySegments(null)).isSameAs(Csv.Io.memorySegments());
        assertThat(Csv.Io.paths(null)).isSameAs(Csv.Io.paths());
        assertThat(Csv.Io.charArrays(null)).isSameAs(Csv.Io.charArrays());
        assertThat(Csv.Io.channels(null)).isSameAs(Csv.Io.channels());
    }

    private List<Object> list(String csv) {
        return sameFromAll(
                csv,
                CSV::list,
                Csv.Io.byteArrays()::list,
                Csv.Io.streams()::list,
                Csv.Io.byteBuffers()::list,
                Csv.Io.memorySegments()::list,
                Csv.Io.paths()::list,
                Csv.Io.charArrays()::list,
                Csv.Io.channels()::list);
    }

    private List<List<Object>> lists(String csv) {
        return sameFromAll(
                csv,
                all(CSV::lists),
                all(Csv.Io.byteArrays()::lists),
                all(Csv.Io.streams()::lists),
                all(Csv.Io.byteBuffers()::lists),
                all(Csv.Io.memorySegments()::lists),
                all(Csv.Io.paths()::lists),
                all(Csv.Io.charArrays()::lists),
                all(Csv.Io.channels()::lists));
    }

    private List<Map<String, Object>> maps(String csv) {
        return sameFromAll(
                csv,
                all(CSV::maps),
                all(Csv.Io.byteArrays()::maps),
                all(Csv.Io.streams()::maps),
                all(Csv.Io.byteBuffers()::maps),
                all(Csv.Io.memorySegments()::maps),
                all(Csv.Io.paths()::maps),
                all(Csv.Io.charArrays()::maps),
                all(Csv.Io.channels()::maps));
    }

    /// Reads from each source type, and checks that all give the same result as the string
    @SuppressWarnings("resource") // Arena.ofAuto() rejects close()
    private <T> T sameFromAll(
            String csv,
            Function<String, T> string,
            Function<byte[], T> bytes,
            Function<InputStream, T> stream,
            Function<ByteBuffer, T> buffer,
            Function<MemorySegment, T> segment,
            Function<Path, T> path,
            Function<char[], T> chars,
            Function<ReadableByteChannel, T> channel) {
        var data = csv.getBytes(StandardCharsets.UTF_8);
        var expected = string.apply(csv);
        assertThat(bytes.apply(data)).describedAs("bytes").isEqualTo(expected);
        assertThat(stream.apply(new ByteArrayInputStream(data)))
                .describedAs("stream")
                .isEqualTo(expected);
        assertThat(stream.apply(trickle(data)))
                .describedAs("stream, 1 byte per read")
                .isEqualTo(expected);
        assertThat(buffer.apply(ByteBuffer.allocateDirect(data.length).put(data).flip()))
                .describedAs("direct buffer")
                .isEqualTo(expected);
        assertThat(segment.apply(Arena.ofAuto()
                        .allocate(Math.max(1, data.length))
                        .asSlice(0, data.length)
                        .copyFrom(MemorySegment.ofArray(data))))
                .describedAs("segment")
                .isEqualTo(expected);
        try {
            var file = Files.write(tempDir.resolve("data-" + System.nanoTime() + ".csv"), data);
            assertThat(path.apply(file)).describedAs("file").isEqualTo(expected);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        assertThat(chars.apply(csv.toCharArray())).describedAs("chars").isEqualTo(expected);
        assertThat(channel.apply(Channels.newChannel(new ByteArrayInputStream(data))))
                .describedAs("channel")
                .isEqualTo(expected);
        assertThat(channel.apply(Channels.newChannel(trickle(data))))
                .describedAs("channel, 1 byte per read")
                .isEqualTo(expected);
        return expected;
    }

    /// Reads the whole stream, and closes it
    private static <I, T> Function<I, List<T>> all(Function<I, Stream<T>> read) {
        return in -> {
            try (var stream = read.apply(in)) {
                return stream.toList();
            }
        };
    }

    private static final CsvIo<String, StringBuilder> CSV = Csv.Io.strings();

    private static Map<String, Object> map(Object... keysAndValues) {
        var map = new LinkedHashMap<String, Object>();
        for (var i = 0; i < keysAndValues.length; i += 2) {
            map.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return map;
    }

    private static InputStream trickle(byte[] bytes) {
        return new ByteArrayInputStream(bytes) {
            @Override
            public synchronized int read(byte[] b, int off, int len) {
                return super.read(b, off, Math.min(len, 1));
            }
        };
    }
}
