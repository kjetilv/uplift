package com.github.kjetilv.uplift.json.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import module java.base;

import com.github.kjetilv.uplift.json.Json;
import com.github.kjetilv.uplift.json.ReadException;
import com.github.kjetilv.uplift.json.callbacks.ValueCallbacks;
import com.github.kjetilv.uplift.json.io.Token;
import com.github.kjetilv.uplift.json.io.TokenResolver;
import com.github.kjetilv.uplift.json.io.objects.ObjectTokens;
import com.github.kjetilv.uplift.json.io.pull.DefaultPullParser;
import org.junit.jupiter.api.Test;

class ObjectTokensTest {
    @Test
    void arrayTokens() {
        assertThat(tokens(List.of(1L, "a", true)))
                .containsExactly(
                        Token.BEGIN_ARRAY,
                        new Token.Number(1L),
                        Token.COMMA,
                        new Token.Str("a"),
                        Token.COMMA,
                        Token.TRUE,
                        Token.END_ARRAY);
    }

    @Test
    void objectTokens() {
        var map = new LinkedHashMap<String, Object>();
        map.put("a", 1L);
        map.put("b", null);

        assertThat(tokens(map))
                .containsExactly(
                        Token.BEGIN_OBJECT,
                        new Token.Field("a"),
                        Token.COLON,
                        new Token.Number(1L),
                        Token.COMMA,
                        new Token.Field("b"),
                        Token.COLON,
                        Token.NULL,
                        Token.END_OBJECT);
    }

    @Test
    void emptyContainersHaveBothTokens() {
        assertThat(tokens(List.of())).containsExactly(Token.BEGIN_ARRAY, Token.END_ARRAY);
        assertThat(tokens(Map.of())).containsExactly(Token.BEGIN_OBJECT, Token.END_OBJECT);
    }

    @Test
    void sameValuesAsParsedJson() {
        List.of(
                        "1",
                        "\"a\"",
                        "true",
                        "null",
                        "[]",
                        "{}",
                        "[[], {}, [[]], null]",
                        "{\"a\": [], \"b\": {}, \"c\": null}",
                        "{\"a\": [1, {\"b\": [2.5, false]}, \"c\"], \"d\": {\"e\": {\"f\": [3]}}, \"g\": \"h\"}")
                .forEach(json -> {
                    var value = Json.Io.strings().object(json);
                    assertThat(pull(value)).as(json).isEqualTo(value);
                });
    }

    @Test
    void collectionsWithoutSequence() {
        assertThat(pull(Set.of(1L))).isEqualTo(List.of(1L));
        assertThat(pull(new HashMap<>(Map.of("a", 1L)).values())).isEqualTo(List.of(1L));
    }

    @Test
    void keysAreConvertedToStrings() {
        var map = new LinkedHashMap<>();
        map.put(1, "a");
        map.put(null, "b");

        assertThat(pull(map)).isEqualTo(Map.of("1", "a", "null", "b"));
    }

    @Test
    void unsupportedValueIsRejected() {
        var tokens = objectTokens(List.of(new Object()));
        assertThat(tokens.next()).isEqualTo(Token.BEGIN_ARRAY);

        assertThatThrownBy(tokens::next).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void noTokensAfterTheLast() {
        var tokens = objectTokens("a");
        assertThat(tokens.done()).isFalse();
        tokens.next();
        assertThat(tokens.done()).isTrue();

        assertThatThrownBy(tokens::next).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void resolvesFieldsOnlyWhenCanonical() {
        var known = new Token.Field("a");
        TokenResolver resolver = (get, offset, length) -> length == 1 && get.applyAsInt(offset) == 'a' ? known : null;

        assertThat(field("a", resolver, true)).isSameAs(known);
        assertThat(field("b", resolver, true)).isSameAs(Token.SKIP_FIELD);
        assertThat(field("b", resolver, false)).isEqualTo(new Token.Field("b"));
    }

    @Test
    void deepNestingDoesNotUseTheStack() {
        var depth = 100_000;
        var nested = Stream.iterate((Object) 1L, value -> Map.of("a", value))
                .skip(depth)
                .findFirst()
                .orElseThrow();

        // Field, colon, begin and end for each level, and the number
        assertThat(count(nested)).isEqualTo(4L * depth + 1);
        assertThatThrownBy(() -> pull(nested)).isInstanceOf(ReadException.class);
    }

    @Test
    void readsOneItemAtATime() {
        var reads = new AtomicInteger();
        var items = new AbstractList<Long>() {
            @Override
            public Long get(int index) {
                reads.incrementAndGet();
                return 1L;
            }

            @Override
            public int size() {
                return 1000;
            }
        };
        var tokens = objectTokens(List.of(items));
        tokens.next();
        tokens.next();
        assertThat(reads).hasValue(0);
        tokens.next();
        assertThat(reads).hasValue(1);
    }

    private static Token field(String name, TokenResolver resolver, boolean canonical) {
        var tokens = new ObjectTokens(Map.of(name, 1L), resolver);
        tokens.next();
        return tokens.nextField(canonical);
    }

    private static ObjectTokens objectTokens(Object object) {
        return new ObjectTokens(object, TokenResolver.DEFAULT);
    }

    private static List<Token> tokens(Object object) {
        var tokens = objectTokens(object);
        var list = new ArrayList<Token>();
        while (!tokens.done()) {
            list.add(tokens.next());
        }
        return list;
    }

    private static long count(Object object) {
        var tokens = objectTokens(object);
        var count = 0L;
        while (!tokens.done()) {
            tokens.next();
            count++;
        }
        return count;
    }

    private static Object pull(Object object) {
        var tokens = objectTokens(object);
        var reference = new AtomicReference<>();
        new DefaultPullParser().pull(tokens, new ValueCallbacks(reference::set));
        assertThat(tokens.done()).isTrue();
        return reference.get();
    }
}
