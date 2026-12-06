package com.github.kjetilv.uplift.json.mame.test;

import module java.base;
import com.github.kjetilv.uplift.edamame.LeafHasher;
import com.github.kjetilv.uplift.hash.Hash;
import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.hash.HashKind.K256;
import com.github.kjetilv.uplift.json.Json;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.mame.CachingSettings;
import com.github.kjetilv.uplift.json.mame.impl.CachingJsonSession;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/// Hash collisions are forced with a leaf hasher that gives the strings `"a"` and `"b"` the same hash.
class CollisionTest {

    @Test
    void handlerGetsCollidingPartAndOnDoneGetsWholeValue() {
        var collisions = new ArrayList<Object>();
        var session = session((_, value) -> collisions.add(value));

        var first = parse(session, """
            { "x": { "y": "a" }, "z": 1 }
            """);
        var second = parse(session, """
            { "x": { "y": "b" }, "z": 1 }
            """);

        assertThat(first).isEqualTo(Map.of("x", Map.of("y", "a"), "z", 1L));
        assertThat(collisions).containsExactly("b");
        assertThat(second).isEqualTo(Map.of("x", Map.of("y", "b"), "z", 1L));
    }

    @Test
    void collisionInListGivesWholeValue() {
        var collisions = new ArrayList<Object>();
        var session = session((_, value) -> collisions.add(value));

        parse(session, """
            [ "a", [ "a" ] ]
            """);
        var second = parse(session, """
            [ "c", [ "b" ] ]
            """);

        assertThat(collisions).containsExactly("b");
        assertThat(second).isEqualTo(List.of("c", List.of("b")));
    }

    /// Parts are canonicalized when they are complete, before the document is complete. A part of a document
    /// that fails to parse is therefore known to the session, and a later value collides with it.
    @Test
    void partsAreCanonicalizedBeforeTheDocumentIsComplete() {
        var collisions = new ArrayList<Object>();
        var session = session((_, value) -> collisions.add(value));

        assertThatThrownBy(() -> parse(session, """
            { "x": { "y": "a" }, "z":
            """)).isInstanceOf(RuntimeException.class);
        parse(session, """
            { "y": "b" }
            """);

        assertThat(collisions).containsExactly("b");
    }

    @Test
    void collisionWithoutHandlerThrows() {
        var session = session(null);
        parse(session, """
            { "y": "a" }
            """);

        assertThatThrownBy(() -> parse(session, """
            { "y": "b" }
            """))
            .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void noCollisionChecksGivesKnownValue() {
        var session = new CachingJsonSession<>(
            HashKind.K256,
            new CachingSettings(false, true),
            null,
            COLLIDING
        );
        parse(session, """
            { "y": "a" }
            """);

        assertThat(parse(session, """
            { "y": "b" }
            """)).isEqualTo(Map.of("y", "a"));
    }

    private static final LeafHasher<K256> REAL = LeafHasher.create(HashKind.K256);

    /// Hashes `"b"` as `"a"`, and all other leaves correctly
    private static final LeafHasher<K256> COLLIDING = leaf ->
        REAL.hash("b".equals(leaf) ? "a" : leaf);

    private static JsonSession session(BiConsumer<Hash<K256>, Object> collisionHandler) {
        return new CachingJsonSession<>(HashKind.K256, null, collisionHandler, COLLIDING);
    }

    private static Object parse(JsonSession session, String json) {
        var reference = new AtomicReference<>();
        Json.instance().parse(json, session.callbacks(reference::set));
        return reference.get();
    }
}
