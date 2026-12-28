package com.github.kjetilv.uplift.json.test.io;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import module java.base;

import com.github.kjetilv.uplift.json.Json;
import com.github.kjetilv.uplift.json.Json.Io;
import org.junit.jupiter.api.Test;

class ByteBufferJsonIoTest {

    private static final Map<String, Object> VALUE = Map.of("a", 1L, "b", List.of("x", "y"));

    @Test
    void writesAtPositionAndMovesIt() {
        var buffer = ByteBuffer.allocate(256);
        buffer.put((byte) '#');

        var length = Io.byteBuffers().write(VALUE, buffer);

        var expected = Json.writeBytes(VALUE);
        assertThat(length).isEqualTo(expected.length);
        assertThat(buffer.position()).isEqualTo(1 + expected.length);
        assertThat(Arrays.copyOfRange(buffer.array(), 1, buffer.position())).isEqualTo(expected);
    }

    @Test
    void writesToDirectBuffer() {
        var buffer = ByteBuffer.allocateDirect(256);

        Io.byteBuffers().write(VALUE, buffer);

        assertThat(Io.byteBuffers().object(buffer.flip())).isEqualTo(VALUE);
    }

    @Test
    void writesMoreThanSinkBuffer() {
        var value = Map.of("s", "x".repeat(10_000));
        var buffer = ByteBuffer.allocate(20_000);

        Io.byteBuffers().write(value, buffer);

        assertThat(Io.byteBuffers().object(buffer.flip())).isEqualTo(value);
    }

    @Test
    void overflowRestoresPosition() {
        var buffer = ByteBuffer.allocate(4);
        buffer.put((byte) '#');

        assertThatThrownBy(() -> Io.byteBuffers().write(VALUE, buffer))
                .hasRootCauseInstanceOf(BufferOverflowException.class);
        assertThat(buffer.position()).isEqualTo(1);
    }

    @Test
    void overflowOfLargeValueRestoresPosition() {
        var value = Map.of("s", "x".repeat(10_000));
        var buffer = ByteBuffer.allocate(5_000);

        assertThatThrownBy(() -> Io.byteBuffers().write(value, buffer))
                .hasRootCauseInstanceOf(BufferOverflowException.class);
        assertThat(buffer.position()).isZero();
    }

    @Test
    void writesWithCharset() {
        var buffer = ByteBuffer.allocate(256);

        Io.byteBuffers(StandardCharsets.UTF_16BE).write(Map.of("a", "b"), buffer);

        assertThat(new String(buffer.array(), 0, buffer.position(), StandardCharsets.UTF_16BE))
                .isEqualTo(new String(Json.writeBytes(Map.of("a", "b")), UTF_8));
    }
}
