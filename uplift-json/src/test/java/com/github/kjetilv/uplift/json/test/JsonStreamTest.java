package com.github.kjetilv.uplift.json.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.Json.Io;
import com.github.kjetilv.uplift.json.ReadException;
import com.github.kjetilv.uplift.json.ReadSession;
import org.junit.jupiter.api.Test;

/// Plain values from [com.github.kjetilv.uplift.json.JsonIo#objects(Object)], `maps` and `arrays`
class JsonStreamTest {
    private static final String VALUES = """
        {"a": 1}
        [2, 3]

        "x" 4 true null{"b": {}}[]
        """;
    private static final List<Object> EXPECTED =
            Arrays.asList(Map.of("a", 1L), List.of(2L, 3L), "x", 4L, true, null, Map.of("b", Map.of()), List.of());

    @Test
    void allInputTypesGiveTheSameValues() {
        var bytes = VALUES.getBytes(UTF_8);
        assertThat(Io.strings().objects(VALUES).toList()).isEqualTo(EXPECTED);
        assertThat(Io.charArrays().objects(VALUES.toCharArray()).toList()).isEqualTo(EXPECTED);
        assertThat(Io.byteArrays().objects(bytes).toList()).isEqualTo(EXPECTED);
        assertThat(Io.byteBuffers().objects(ByteBuffer.wrap(bytes)).toList()).isEqualTo(EXPECTED);
        assertThat(Io.memorySegments().objects(MemorySegment.ofArray(bytes)).toList())
                .isEqualTo(EXPECTED);
        assertThat(Io.streams().objects(new ByteArrayInputStream(bytes)).toList())
                .isEqualTo(EXPECTED);
        assertThat(Io.channels()
                        .objects(Channels.newChannel(new ByteArrayInputStream(bytes)))
                        .toList())
                .isEqualTo(EXPECTED);
    }

    @Test
    void emptyInputGivesEmptyStream() {
        assertThat(Io.strings().objects("")).isEmpty();
        assertThat(Io.strings().objects(" \n\n ")).isEmpty();
    }

    @Test
    void mapsGiveOneMapForEachObject() {
        assertThat(Io.strings().maps("{\"a\": 1}\n{}{\"b\": [2, null]}"))
                .containsExactly(Map.of("a", 1L), Map.of(), Collections.singletonMap("b", Arrays.asList(2L, null)));
        assertThat(Io.strings().maps("\n")).isEmpty();
    }

    @Test
    void arraysGiveOneListForEachArray() {
        assertThat(Io.strings().arrays("[1, \"a\"]\n[][{\"b\": 2}, [3]]").toList())
                .isEqualTo(List.of(List.of(1L, "a"), List.of(), List.of(Map.of("b", 2L), List.of(3L))));
        assertThat(Io.strings().arrays("\n")).isEmpty();
    }

    @Test
    void otherTypesFailWhenTheyAreRead() {
        List.of("[1]", "1", "\"x\"", "true", "null").forEach(json -> {
            var maps = Io.strings().maps("{} " + json + " {}").iterator();
            assertThat(maps.next()).as(json).isEmpty();
            assertThatThrownBy(maps::next)
                    .as(json)
                    .isInstanceOf(ReadException.class)
                    .hasMessageContaining("Expected object")
                    .hasMessageContaining("near byte");
        });
        List.of("{\"a\": 1}", "1", "\"x\"", "true", "null").forEach(json -> {
            var arrays = Io.strings().arrays("[] " + json + " []").iterator();
            assertThat(arrays.next()).as(json).isEmpty();
            assertThatThrownBy(arrays::next)
                    .as(json)
                    .isInstanceOf(ReadException.class)
                    .hasMessageContaining("Expected array")
                    .hasMessageContaining("near byte");
        });
    }

    @Test
    void usesTheSession() {
        var completed = new ArrayList<>();
        ReadSession session = onDone -> ReadSession.createDefault().callbacks(value -> {
            completed.add(value);
            onDone.accept(value);
        });

        assertThat(Io.strings(session).objects("1 2")).containsExactly(1L, 2L);
        assertThat(completed).containsExactly(1L, 2L);
    }

    @Test
    void invalidJsonFailsWhenItIsRead() {
        List.of("1, 2", "1 }", "1 tru", "1 {\"a\": ", "1 [2").forEach(json -> {
            var values = Io.strings().objects(json).iterator();
            assertThat(values.next()).as(json).isEqualTo(1L);
            assertThatThrownBy(values::next).as(json).isInstanceOf(ReadException.class);
        });
    }

    @Test
    void parseMultiAcceptsEmptyInput() {
        var callbacks = new Callbacks() {};

        assertThat(Io.strings().parseMulti("", callbacks)).isSameAs(callbacks);
        assertThat(Io.strings().parseMulti("\n", callbacks)).isSameAs(callbacks);
    }
}
