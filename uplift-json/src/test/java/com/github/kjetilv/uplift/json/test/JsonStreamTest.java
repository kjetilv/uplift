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

/// Plain values from [com.github.kjetilv.uplift.json.JsonIo#stream(Object)]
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
        assertThat(Io.strings().stream(VALUES).toList()).isEqualTo(EXPECTED);
        assertThat(Io.charArrays().stream(VALUES.toCharArray()).toList()).isEqualTo(EXPECTED);
        assertThat(Io.byteArrays().stream(bytes).toList()).isEqualTo(EXPECTED);
        assertThat(Io.byteBuffers().stream(ByteBuffer.wrap(bytes)).toList()).isEqualTo(EXPECTED);
        assertThat(Io.memorySegments().stream(MemorySegment.ofArray(bytes)).toList())
                .isEqualTo(EXPECTED);
        assertThat(Io.streams().stream(new ByteArrayInputStream(bytes)).toList())
                .isEqualTo(EXPECTED);
        assertThat(Io.channels().stream(Channels.newChannel(new ByteArrayInputStream(bytes)))
                        .toList())
                .isEqualTo(EXPECTED);
    }

    @Test
    void emptyInputGivesEmptyStream() {
        assertThat(Io.strings().stream("")).isEmpty();
        assertThat(Io.strings().stream(" \n\n ")).isEmpty();
    }

    @Test
    void usesTheSession() {
        var completed = new ArrayList<>();
        ReadSession session = onDone -> ReadSession.createDefault().callbacks(value -> {
            completed.add(value);
            onDone.accept(value);
        });

        assertThat(Io.strings(session).stream("1 2")).containsExactly(1L, 2L);
        assertThat(completed).containsExactly(1L, 2L);
    }

    @Test
    void invalidJsonFailsWhenItIsRead() {
        List.of("1, 2", "1 }", "1 tru", "1 {\"a\": ", "1 [2").forEach(json -> {
            var values = Io.strings().stream(json).iterator();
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
