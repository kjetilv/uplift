package com.github.kjetilv.uplift.json.test.io;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.Json;
import com.github.kjetilv.uplift.json.Json.Io;
import com.github.kjetilv.uplift.json.callbacks.DefaultJsonSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ByteChannelJsonIoTest {

    private static final Map<String, Object> VALUE = Map.of("a", 1L, "b", List.of("x", "y"));

    @Test
    void readsFromChannel() {
        assertThat(Io.channels().read(channel(Json.writeBytes(VALUE)))).isEqualTo(VALUE);
    }

    @Test
    void readsMapAndArray() {
        assertThat(Io.channels().map(channel(Json.writeBytes(VALUE)))).isEqualTo(VALUE);
        assertThat(Io.channels().array(channel(Json.writeBytes(List.of(1L, 2L)))))
                .isEqualTo(List.of(1L, 2L));
    }

    @Test
    void readsMoreThanOneWindow() {
        var value = Map.of("s", "x".repeat(100_000));

        assertThat(Io.channels().read(channel(Json.writeBytes(value)))).isEqualTo(value);
    }

    @Test
    void readsEmptyChannelAsNull() {
        assertThat(Io.channels().read(channel(new byte[0]))).isNull();
    }

    @Test
    void readsWhatChannelWriteWrote(@TempDir Path dir) throws IOException {
        var file = dir.resolve("value.json");
        try (var out = FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.WRITE)) {
            Io.channels().write(VALUE, out);
        }
        try (var in = FileChannel.open(file, StandardOpenOption.READ)) {
            assertThat(Io.channels().read(in)).isEqualTo(VALUE);
        }
    }

    @Test
    void parsesMultipleValues() {
        var lines = new ArrayList<Object>();
        var bytes = "{\"a\":1}\n{\"a\":2}\n".getBytes(StandardCharsets.UTF_8);

        Io.channels().parseMulti(channel(bytes), collecting(lines));

        assertThat(lines).hasSize(2);
    }

    @Test
    void rejectsTrailingContent() {
        assertThatThrownBy(() -> Io.channels().read(channel("{} {}".getBytes(StandardCharsets.UTF_8))))
                .hasMessageContaining("Unexpected content after value");
    }

    @Test
    void rejectsNonBlockingChannel() throws IOException {
        var pipe = Pipe.open();
        try (var source = pipe.source();
                var sink = pipe.sink()) {
            source.configureBlocking(false);

            assertThatThrownBy(() -> Io.channels().read(source)).isInstanceOf(IllegalArgumentException.class);
        }
    }

    private static ReadableByteChannel channel(byte[] bytes) {
        return Channels.newChannel(new ByteArrayInputStream(bytes));
    }

    private static Callbacks collecting(List<Object> lines) {
        return new DefaultJsonSession().callbacks(lines::add);
    }
}
