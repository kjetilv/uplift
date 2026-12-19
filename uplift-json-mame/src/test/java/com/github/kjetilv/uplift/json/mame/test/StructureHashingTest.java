package com.github.kjetilv.uplift.json.mame.test;

import static org.assertj.core.api.Assertions.assertThat;

import module java.base;

import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.json.JsonIos;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.mame.MemoizingJsonSessions;
import com.github.kjetilv.uplift.json.mame.MemoizingSettings;
import org.junit.jupiter.api.Test;

/// Structure hashes must separate maps, lists and null, ignore key order, and match the stored content.
class StructureHashingTest {
    @Test
    void mapAndListAreKeptApartWithoutCollisionChecks() {
        var session = session(false);
        parse(session, """
            { "k": { "": "x" } }
            """);

        assertThat(parse(session, """
            { "k": [ "x" ] }
            """)).isEqualTo(Map.of("k", List.of("x")));
    }

    @Test
    void emptyMapEmptyListAndNullAreKeptApartWithoutCollisionChecks() {
        var session = session(true);
        parse(session, """
            { "a": {} }
            """);

        assertThat(parse(session, """
            { "a": [] }
            """)).isEqualTo(Map.of("a", List.of()));

        var withNull = (Map<?, ?>) parse(session, """
            { "a": null }
            """);
        assertThat(withNull.containsKey("a")).isTrue();
        assertThat(withNull.get("a")).isNull();
    }

    @Test
    void keyOrderDoesNotAffectSharing() {
        var session = MemoizingJsonSessions.create(HashKind.K256);

        var first = parse(session, """
            { "a": 1, "b": { "c": 2, "d": 3 } }
            """);
        var second = parse(session, """
            { "b": { "d": 3, "c": 2 }, "a": 1 }
            """);

        assertThat(second).isSameAs(first);
    }

    @Test
    void droppedNullFieldDoesNotAffectSharing() {
        var session = droppingNullsSession();

        var first = parse(session, """
            { "a": null, "b": 1 }
            """);
        var second = parse(session, """
            { "b": 1 }
            """);

        assertThat(first).isEqualTo(Map.of("b", 1L));
        assertThat(second).isSameAs(first);
    }

    @Test
    void droppedNullElementDoesNotAffectSharing() {
        var session = droppingNullsSession();

        var first = parse(session, """
            { "a": [ 1, null, 2 ] }
            """);
        var second = parse(session, """
            { "a": [ 1, 2 ] }
            """);

        assertThat(second).isSameAs(first);
    }

    @Test
    void duplicateKeyDoesNotAffectSharing() {
        var session = MemoizingJsonSessions.create(HashKind.K256);

        var first = parse(session, """
            { "a": 1, "a": 2 }
            """);
        var second = parse(session, """
            { "a": 2 }
            """);

        assertThat(first).isEqualTo(Map.of("a", 2L));
        assertThat(second).isSameAs(first);
    }

    /// Nulls are kept by default, so these sessions ask to drop them
    private static JsonSession droppingNullsSession() {
        return MemoizingJsonSessions.create(HashKind.K256, new MemoizingSettings(false, false));
    }

    private static JsonSession session(boolean preserveNulls) {
        return MemoizingJsonSessions.create(HashKind.K256, new MemoizingSettings(preserveNulls, true));
    }

    private static Object parse(JsonSession session, String json) {
        var reference = new AtomicReference<>();
        JsonIos.strings().parse(json, session.callbacks(reference::set));
        return reference.get();
    }
}
