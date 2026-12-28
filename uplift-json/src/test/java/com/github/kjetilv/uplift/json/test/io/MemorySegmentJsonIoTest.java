package com.github.kjetilv.uplift.json.test.io;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import module java.base;

import com.github.kjetilv.uplift.json.Json;
import com.github.kjetilv.uplift.json.Json.Io;
import org.junit.jupiter.api.Test;

class MemorySegmentJsonIoTest {

    private static final Map<String, Object> VALUE = Map.of("a", 1L, "b", List.of("x", "y"));

    @Test
    void writesFromStartAndReturnsLength() {
        try (var arena = Arena.ofConfined()) {
            var segment = arena.allocate(256);

            var length = Io.memorySegments().write(VALUE, segment);

            var expected = Json.writeBytes(VALUE);
            assertThat(length).isEqualTo(expected.length);
            assertThat(segment.asSlice(0, length).toArray(ValueLayout.JAVA_BYTE))
                    .isEqualTo(expected);
            assertThat(Io.memorySegments().object(segment.asSlice(0, length))).isEqualTo(VALUE);
        }
    }

    @Test
    void writesToSlice() {
        try (var arena = Arena.ofConfined()) {
            var segment = arena.allocate(256);
            segment.set(ValueLayout.JAVA_BYTE, 0, (byte) '#');

            var length = Io.memorySegments().write(VALUE, segment.asSlice(1));

            assertThat(segment.get(ValueLayout.JAVA_BYTE, 0)).isEqualTo((byte) '#');
            assertThat(Io.memorySegments().object(segment.asSlice(1, length))).isEqualTo(VALUE);
        }
    }

    @Test
    void writesMoreThanSinkBuffer() {
        var value = Map.of("s", "x".repeat(10_000));
        try (var arena = Arena.ofConfined()) {
            var segment = arena.allocate(20_000);

            var length = Io.memorySegments().write(value, segment);

            assertThat(Io.memorySegments().object(segment.asSlice(0, length))).isEqualTo(value);
        }
    }

    @Test
    void overflowThrows() {
        try (var arena = Arena.ofConfined()) {
            var segment = arena.allocate(4);

            assertThatThrownBy(() -> Io.memorySegments().write(VALUE, segment))
                    .hasRootCauseInstanceOf(IndexOutOfBoundsException.class);
        }
    }

    @Test
    void writesToHeapSegment() {
        var segment = MemorySegment.ofArray(new byte[256]);

        var length = Io.memorySegments().write(VALUE, segment);

        assertThat(Io.memorySegments().object(segment.asSlice(0, length))).isEqualTo(VALUE);
    }
}
