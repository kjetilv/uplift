package com.github.kjetilv.uplift.json.mame.test;

import static org.assertj.core.api.Assertions.assertThat;

import module java.base;

import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.json.Json;
import com.github.kjetilv.uplift.json.JsonIos;
import com.github.kjetilv.uplift.json.StringJsonIo;
import com.github.kjetilv.uplift.json.mame.MemoizingJsonSessions;
import com.github.kjetilv.uplift.json.mame.MemoizingSettings;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

class JsonSessionTest {
    @SuppressWarnings("unchecked")
    @Test
    void testLists() {
        var reference = new AtomicReference<>();
        var jsonSession = MemoizingJsonSessions.create(HashKind.K256);
        JsonIos.strings()
                .parse(
                        // language=json
                        """
                        [
                          { "foo": "bar" },
                          { "foo": "bar" }
                        ]
                        """, jsonSession.callbacks(reference::set));
        assertThat(reference)
                .hasValueSatisfying(value -> assertThat(value)
                        .asInstanceOf(InstanceOfAssertFactories.LIST)
                        .satisfies(JsonSessionTest::sameValues));

        var objects = (List<Object>) reference.get();
        var foobar = (Map<String, Object>) objects.getFirst();

        var reference2 = new AtomicReference<>();
        JsonIos.strings()
                .parse(
                        // language=json
                        """
                        {
                          "zip" : [
                              { "foo": "bar" },
                              { "foo": "bar" }
                          ]
                        }
                        """, jsonSession.callbacks(reference2::set));
        var zip = (Map<String, Object>) reference2.get();
        var list = (List<Map<String, Object>>) zip.get("zip");
        assertThat(list)
                .satisfies(JsonSessionTest::sameValues)
                .allSatisfy(m -> assertThat(m).isSameAs(foobar));
    }

    @SuppressWarnings("unchecked")
    @Test
    void preservesNullValues() {
        var reference = new AtomicReference<>();
        var jsonSession = MemoizingJsonSessions.create(HashKind.K256, MemoizingSettings.DEFAULT);
        JsonIos.strings()
                .parse(
                        // language=json
                        """
                        { "a": null, "b": 1, "c": { "d": null } }
                        """, jsonSession.callbacks(reference::set));

        var map = (Map<String, Object>) reference.get();
        assertThat(map).containsOnlyKeys("a", "b", "c");
        assertThat(map.get("a")).isNull();
        assertThat(((Map<String, Object>) map.get("c")).get("d")).isNull();
    }

    @Test
    void passesOnRootNull() {
        for (var preserveNulls : List.of(false, true)) {
            var called = new AtomicBoolean();
            var reference = new AtomicReference<>("not set");
            var jsonSession = MemoizingJsonSessions.create(HashKind.K256, new MemoizingSettings(preserveNulls, false));
            JsonIos.strings().parse("null", jsonSession.callbacks(value -> {
                called.set(true);
                reference.set((String) value);
            }));
            assertThat(called).describedAs("preserveNulls: %s", preserveNulls).isTrue();
            assertThat(reference).hasNullValue();
        }
    }

    @Test
    void passesOnRootScalars() {
        var jsonSession = MemoizingJsonSessions.create(HashKind.K256);
        var reference = new AtomicReference<>();
        JsonIos.strings().parse("42", jsonSession.callbacks(reference::set));
        assertThat(reference).hasValue(42L);
        JsonIos.strings().parse("\"s\"", jsonSession.callbacks(reference::set));
        assertThat(reference).hasValue("s");
        JsonIos.strings().parse("true", jsonSession.callbacks(reference::set));
        assertThat(reference).hasValue(true);
    }

    @Test
    void testListsSession() {
        var reference = new AtomicReference<>();
        var jsonSession = MemoizingJsonSessions.create(HashKind.K256);
        var json = Json.instance(jsonSession);

        var string =
                // language=json
                """
                [
                  { "foo": "bar" },
                  { "foo": "bar" }
                ]
                """;
        var callbacks = jsonSession.callbacks(reference::set);
        var jsonIo = new StringJsonIo(jsonSession);
        jsonIo.parse(string, callbacks);

        var sharedSessionList = jsonIo.array(string);
        assertThat(reference)
                .hasValueSatisfying(value -> assertThat(value)
                        .asInstanceOf(InstanceOfAssertFactories.LIST)
                        .satisfies(list -> assertThat(list).isSameAs(sharedSessionList)));
    }

    @SuppressWarnings("unchecked")
    @Test
    void testMaps() {
        var reference = new AtomicReference<>();
        var jsonSession = MemoizingJsonSessions.create(HashKind.K256);
        JsonIos.strings()
                .parse(
                        // language=json
                        """
                        {
                          "zip": { "foo": "bar" },
                          "zot": { "foo": "bar" }
                        }
                        """, jsonSession.callbacks(reference::set));
        assertThat(reference)
                .hasValueSatisfying(value -> assertThat(value)
                        .asInstanceOf(InstanceOfAssertFactories.MAP)
                        .satisfies(JsonSessionTest::sameValues));

        var foobar = ((Map<String, Object>) reference.get()).get("zip");

        var reference2 = new AtomicReference<>();
        JsonIos.strings()
                .parse(
                        // language=json
                        """
                        {
                          "a": { "foo": "bar" },
                          "b": { "foo": "bar" }
                        }
                        """, jsonSession.callbacks(reference2::set));
        assertThat(reference2)
                .hasValueSatisfying(value -> assertThat(value)
                        .asInstanceOf(InstanceOfAssertFactories.MAP)
                        .satisfies(map -> {
                            allSame(map.values(), map.values());
                            allSame(map.values(), List.of(foobar));
                        }));

        var reference3 = new AtomicReference<>();
        JsonIos.strings()
                .parse(
                        // language=json
                        """
                        {
                          "a": { "foo": "bar" },
                          "b": { "foo": "bar" }
                        }
                        """, jsonSession.callbacks(reference3::set));
        assertThat(reference3).hasValueSatisfying(r3 -> assertThat(r3).isSameAs(reference2.get()));
    }

    @Test
    void testMapsSession() {
        var reference = new AtomicReference<>();
        var jsonSession = MemoizingJsonSessions.create(HashKind.K256);
        var json =
                // language=json
                """
                {
                  "zip": { "foo": "bar" },
                  "zot": { "foo": "bar" }
                }
                """;
        JsonIos.strings().parse(json, jsonSession.callbacks(reference::set));
        var sharedSessionMap = new StringJsonIo(jsonSession).map(json);
        assertThat(reference)
                .hasValueSatisfying(value -> assertThat(value)
                        .asInstanceOf(InstanceOfAssertFactories.MAP)
                        .satisfies(map -> assertThat(map).isSameAs(sharedSessionMap)));
    }

    private static void sameValues(Map<Object, Object> m) {
        allSame(m.values(), m.values());
    }

    private static void sameValues(Collection<?> c1) {
        allSame(c1, c1);
    }

    private static void allSame(Collection<?> c1, Collection<?> c2) {
        assertThat(c1)
                .allSatisfy(value -> assertThat(c2)
                        .allSatisfy(otherValue -> assertThat(otherValue).isSameAs(value)));
    }
}
