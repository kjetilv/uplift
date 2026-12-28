package com.github.kjetilv.uplift.json.test.io;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import module java.base;

import com.github.kjetilv.uplift.json.Json;
import com.github.kjetilv.uplift.json.Json.Io;
import org.junit.jupiter.api.Test;

class CharJsonIoTest {

    private static final Map<String, Object> VALUE = Map.of("a", "æøå", "b", List.of(1L, 2L));

    @Test
    void writesAtPositionAndMovesIt() {
        var buffer = CharBuffer.allocate(256);
        buffer.put('#');

        var length = Io.charArrays().write(VALUE, buffer);

        var expected = Json.write(VALUE);
        assertThat(length).isEqualTo(expected.length());
        assertThat(buffer.position()).isEqualTo(1 + expected.length());
        assertThat(buffer.flip().toString()).isEqualTo("#" + expected);
    }

    @Test
    void writesIntoPartOfArray() {
        var array = new char[256];
        array[0] = '#';

        var length = Io.charArrays().write(VALUE, CharBuffer.wrap(array, 1, array.length - 1));

        assertThat(array[0]).isEqualTo('#');
        assertThat(Io.charArrays().object(Arrays.copyOfRange(array, 1, 1 + (int) length)))
                .isEqualTo(VALUE);
    }

    @Test
    void writesIntoSlicedBuffer() {
        var array = new char[256];
        var slice = CharBuffer.wrap(array).position(10).slice();

        var length = Io.charArrays().write(VALUE, slice);

        assertThat(new String(array, 10, (int) length)).isEqualTo(Json.write(VALUE));
    }

    @Test
    void writesIntoDirectBuffer() {
        var buffer = ByteBuffer.allocateDirect(512).asCharBuffer();

        Io.charArrays().write(VALUE, buffer);

        assertThat(buffer.flip().toString()).isEqualTo(Json.write(VALUE));
    }

    @Test
    void overflowLeavesBufferUnchanged() {
        var buffer = CharBuffer.allocate(8);
        buffer.put('#');

        assertThatThrownBy(() -> Io.charArrays().write(VALUE, buffer)).isInstanceOf(BufferOverflowException.class);
        assertThat(buffer.position()).isEqualTo(1);
        assertThat(buffer.array()).containsOnly('#', '\0');
    }

    @Test
    void readOnlyBufferThrows() {
        var buffer = CharBuffer.allocate(256).asReadOnlyBuffer();

        assertThatThrownBy(() -> Io.charArrays().write(VALUE, buffer)).isInstanceOf(ReadOnlyBufferException.class);
    }
}
