package com.github.kjetilv.uplift.json.samplegen.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.kjetilv.uplift.json.ReadException;
import com.github.kjetilv.uplift.json.rw.JsonRW;
import com.github.kjetilv.uplift.json.samplegen.User;
import com.github.kjetilv.uplift.json.samplegen.Users;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.channels.Channels;
import java.nio.channels.ClosedChannelException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.assertj.core.api.AbstractThrowableAssert;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/// Lazy streams of records from [JsonRW], also with values that are not valid
class JsonRecordStreamTest {
    private static final JsonRW<CsvJsonRow> RW = CsvJsonRowRW.INSTANCE;
    private static final String A = "{\"id\": 1, \"code\": \"abc\", \"active\": true}";
    private static final String B = "{\"id\": 2}";
    private static final CsvJsonRow ROW_A = new CsvJsonRow(1, "abc", true);
    /// Has no values from the object before it
    private static final CsvJsonRow ROW_B = new CsvJsonRow(2, null, false);

    @TempDir
    private Path tempDir;

    @Test
    void allSourcesGiveTheSameRecords() throws IOException {
        var json = A + "\n" + B + "\n";
        var bytes = json.getBytes(UTF_8);
        var file = Files.writeString(tempDir.resolve("rows.jsonl"), json);

        assertThat(RW.jsonStream(bytes)).containsExactly(ROW_A, ROW_B);
        assertThat(RW.jsonStream(new ByteArrayInputStream(bytes))).containsExactly(ROW_A, ROW_B);
        assertThat(RW.jsonStream(Channels.newChannel(new ByteArrayInputStream(bytes)), bytes.length))
                .containsExactly(ROW_A, ROW_B);
        try (var rows = RW.jsonStream(file)) {
            assertThat(rows).containsExactly(ROW_A, ROW_B);
        }
    }

    @Test
    void lineEndsAreNotNecessary() {
        assertThat(stream(A + B)).containsExactly(ROW_A, ROW_B);
        assertThat(stream("\n\n" + A + "\r\n\n " + B)).containsExactly(ROW_A, ROW_B);
        assertThat(stream(A.replace(",", ",\n") + B)).containsExactly(ROW_A, ROW_B);
        assertThat(stream("")).isEmpty();
    }

    @Test
    void channelIsNotReadPastLength() {
        var bytes = (A + B).getBytes(UTF_8);

        assertThat(RW.jsonStream(Channels.newChannel(new ByteArrayInputStream(bytes)), A.length()))
                .containsExactly(ROW_A);
    }

    @Test
    void valuesAreReadOnlyWhenAsked() {
        assertThat(stream(A + B + "not json").limit(2)).containsExactly(ROW_A, ROW_B);
    }

    /// An open source, such as a socket, must not hold back a complete record until more data comes
    @Test
    void recordDoesNotWaitForTheNext() {
        var bytes = (A + "\n").getBytes(UTF_8);
        var open = new InputStream() {
            private boolean given;

            @Override
            public int read() {
                throw new AssertionError("Reads past the available data");
            }

            @Override
            public int read(byte[] dst, int offset, int length) {
                if (given) {
                    throw new AssertionError("Reads past the available data");
                }
                given = true;
                System.arraycopy(bytes, 0, dst, offset, bytes.length);
                return bytes.length;
            }
        };

        assertThat(RW.jsonStream(open).findFirst()).contains(ROW_A);
    }

    @Test
    void invalidJsonFails() {
        List.of(A + "," + B, A + "{\"id\": }", A + "{\"id\": 2")
                .forEach(json -> assertFailsAfterFirst(json).isInstanceOf(ReadException.class));
    }

    @Test
    void valueThatIsNotOneObjectFails() {
        List.of("1", "null", "true", "[]", "[" + A + "," + B + "]")
                .forEach(value -> assertFailsAfterFirst(A + "\n" + value + "\n" + B)
                        .isInstanceOf(ReadException.class)
                        .hasMessageContaining("Expected one result"));
    }

    @Test
    void fieldValueThatDoesNotFitFails() {
        assertFailsAfterFirst(A + "{\"id\": 3000000000}" + B).isInstanceOf(IllegalStateException.class);

        Stream<User> users = Users.INSTANCE.jsonStream("{\"address\": {\"modifier\": \"X\"}}".getBytes(UTF_8));
        assertThatThrownBy(users::toList).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void closingTheStreamClosesTheFile() throws IOException {
        var file = Files.writeString(tempDir.resolve("rows.jsonl"), A + " ".repeat(1_000_000) + B);
        var rows = RW.jsonStream(file);
        var iterator = rows.iterator();
        assertThat(iterator.next()).isEqualTo(ROW_A);

        rows.close();

        assertThatThrownBy(iterator::next).hasRootCauseInstanceOf(ClosedChannelException.class);
    }

    @Test
    void missingFileFails() {
        assertThatThrownBy(() -> RW.jsonStream(tempDir.resolve("missing.jsonl")))
                .isInstanceOf(UncheckedIOException.class);
    }

    private static AbstractThrowableAssert<?, ? extends Throwable> assertFailsAfterFirst(String json) {
        var rows = stream(json).iterator();
        assertThat(rows.next()).as(json).isEqualTo(ROW_A);
        return assertThatThrownBy(rows::next).as(json);
    }

    private static Stream<CsvJsonRow> stream(String json) {
        return RW.jsonStream(json.getBytes(UTF_8));
    }
}
