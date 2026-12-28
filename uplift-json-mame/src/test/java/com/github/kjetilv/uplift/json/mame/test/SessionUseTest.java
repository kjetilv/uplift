package com.github.kjetilv.uplift.json.mame.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import module java.base;

import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.json.Json.Io;
import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.mame.MemoizingJsonSessions;
import com.github.kjetilv.uplift.json.mame.MemoizingSettings;
import org.junit.jupiter.api.Test;

/// Sessions must share values with both hash kinds, for several values in one input, and between parses
/// on different threads.
class SessionUseTest {
    @Test
    void k128SharesEqualValues() {
        var session = MemoizingJsonSessions.create128();

        var first = parse(session, """
            { "a": { "b": [ 1, "x" ] }, "c": { "b": [ 1, "x" ] } }
            """);
        var second = parse(session, """
            { "c": { "b": [ 1, "x" ] }, "a": { "b": [ 1, "x" ] } }
            """);

        assertThat(first)
                .isEqualTo(Map.of(
                        "a", Map.of("b", List.of(1L, "x")),
                        "c", Map.of("b", List.of(1L, "x"))));
        assertThat(first.get("a")).isSameAs(first.get("c"));
        assertThat(second).isSameAs(first);
    }

    @Test
    void sharesDuplicatesInsideOneDocument() {
        for (var collisionsNeverHappen : List.of(false, true)) {
            var session =
                    MemoizingJsonSessions.create(HashKind.K256, new MemoizingSettings(false, collisionsNeverHappen));

            var value = parse(session, """
                { "a": { "b": [ 1, { "c": "x" } ] }, "d": [ { "b": [ 1, { "c": "x" } ] }, { "c": "x" } ] }
                """);

            var a = (Map<?, ?>) value.get("a");
            var d = (List<?>) value.get("d");
            assertThat(d.get(0))
                    .describedAs("collisionsNeverHappen: %s", collisionsNeverHappen)
                    .isSameAs(a);
            assertThat(d.get(1)).isSameAs(((List<?>) a.get("b")).get(1));
        }
    }

    @Test
    void parseMultiPassesOnEachValue() {
        var session = MemoizingJsonSessions.create256();
        var values = new ArrayList<>();

        Io.strings().parseMulti(MULTI, session.callbacks(values::add));

        assertMultiValues(values);
    }

    @Test
    void parseMultiFromStreamPassesOnEachValue() {
        var session = MemoizingJsonSessions.create256();
        var values = new ArrayList<>();

        Io.streams().parseMulti(new ByteArrayInputStream(MULTI.getBytes(UTF_8)), session.callbacks(values::add));

        assertMultiValues(values);
    }

    @Test
    void streamsShareEqualValues() {
        var session = MemoizingJsonSessions.create256();

        var maps = Io.strings(session).maps("{\"a\": [1, 2]} {\"a\": [1, 2]}").toList();
        var arrays = Io.strings(session).arrays("[1, 2] [1, 2]").toList();

        assertThat(maps).hasSize(2);
        assertThat(maps.get(1)).isSameAs(maps.get(0));
        assertThat(arrays).hasSize(2);
        assertThat(arrays.get(0)).isSameAs(arrays.get(1)).isSameAs(maps.get(0).get("a"));
    }

    @Test
    void concurrentParsesShareValues() throws Exception {
        var session = MemoizingJsonSessions.create256();
        var start = new CountDownLatch(1);
        List<Future<List<Map<String, Object>>>> futures;
        try (var executor = Executors.newFixedThreadPool(THREADS)) {
            futures = IntStream.range(0, THREADS)
                    .mapToObj(thread -> executor.submit(() -> {
                        start.await();
                        return IntStream.range(0, PARSES)
                                .mapToObj(i -> parse(session, DOCUMENTS.get((thread + i) % DOCUMENTS.size())))
                                .toList();
                    }))
                    .toList();
            start.countDown();
        }
        var results = new ArrayList<Map<String, Object>>();
        for (var future : futures) {
            results.addAll(future.get());
        }

        var first = results.getFirst();
        assertThat(first)
                .isEqualTo(Map.of(
                        "id", 1L,
                        "tags", List.of("a", "b"),
                        "owner", Map.of("name", "n", "roles", List.of("r"))));
        assertThat(results)
                .hasSize(THREADS * PARSES)
                .allSatisfy(result -> assertThat(result).isSameAs(first));
    }

    private static final int THREADS = 8;
    private static final int PARSES = 200;
    /// Equal documents, with keys in different orders
    private static final List<String> DOCUMENTS = List.of("""
        { "id": 1, "tags": [ "a", "b" ], "owner": { "name": "n", "roles": [ "r" ] } }
        """, """
        { "owner": { "roles": [ "r" ], "name": "n" }, "id": 1, "tags": [ "a", "b" ] }
        """, """
        { "tags": [ "a", "b" ], "owner": { "name": "n", "roles": [ "r" ] }, "id": 1 }
        """);
    private static final String MULTI = """
        { "a": { "b": 1 } }
        { "a": { "b": 1 } }
        null
        [ 1, "x" ]
        42
        """;

    private static void assertMultiValues(List<Object> values) {
        assertThat(values)
                .containsExactly(
                        Map.of("a", Map.of("b", 1L)), Map.of("a", Map.of("b", 1L)), null, List.of(1L, "x"), 42L);
        assertThat(values.get(1)).isSameAs(values.get(0));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> parse(ReadSession session, String json) {
        var reference = new AtomicReference<>();
        Io.strings().parse(json, session.callbacks(reference::set));
        return (Map<String, Object>) reference.get();
    }
}
