package com.github.kjetilv.uplift.json.test.io;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import module java.base;

import com.github.kjetilv.uplift.json.Json;
import com.github.kjetilv.uplift.json.Json.Io;
import org.junit.jupiter.api.Test;

/// [com.github.kjetilv.uplift.json.JsonIo#write(Object, Object)] returns the length of the JSON it wrote,
/// not the length of the output after the write.
class WriteLengthTest {

    private static final Map<String, Object> VALUE = Map.of("a", "æøå", "b", List.of(1L, 2L));

    @Test
    void stringBuilderLengthIsChars() {
        var sb = new StringBuilder("prefix");

        var length = Io.strings().write(VALUE, sb);

        assertThat(length).isEqualTo(Json.write(VALUE).length());
        assertThat(sb.length()).isEqualTo("prefix".length() + length);
    }

    @Test
    void byteArrayOutputStreamLengthIsBytes() {
        var out = new ByteArrayOutputStream();
        out.writeBytes("prefix".getBytes(UTF_8));

        var length = Io.byteArrays().write(VALUE, out);

        assertThat(length).isEqualTo(Json.writeBytes(VALUE).length);
        assertThat(out.size()).isEqualTo("prefix".length() + length);
    }

    @Test
    void streamLengthIsBytes() {
        var out = new ByteArrayOutputStream();

        var length = Io.streams().write(VALUE, out);

        assertThat(length).isEqualTo(out.size());
    }

    @Test
    void channelLengthIsBytes() {
        var out = new ByteArrayOutputStream();

        var length = Io.channels().write(VALUE, Channels.newChannel(out));

        assertThat(length).isEqualTo(out.size());
    }
}
