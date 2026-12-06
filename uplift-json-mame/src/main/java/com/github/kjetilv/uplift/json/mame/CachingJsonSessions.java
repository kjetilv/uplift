package com.github.kjetilv.uplift.json.mame;

import module java.base;
import com.github.kjetilv.uplift.hash.Hash;
import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.mame.impl.CachingJsonSession;

/// Creates [JSON sessions][JsonSession] that share equal values between parses. A session keeps one
/// canonical instance of each distinct map, list and leaf value it has parsed. A later parse that contains
/// an equal value gets the same instance.
///
/// The parsed values are immutable. Note these properties:
/// * The order of keys in a map is not kept. Map hashes do not depend on key order, so two maps with the
///   same entries in a different order share one instance. The iteration order of a map is not specified,
///   and JSON written from it can have its keys in a different order than the input.
/// * The cache of a session has no limit and no eviction. It holds all distinct values and key names that
///   the session has parsed, long strings included, for the life of the session. Use a session for a
///   bounded set of inputs, and release it when they are parsed.
/// * Each map, list and leaf value is replaced by its shared instance as soon as it is parsed, before the
///   document is complete. A large document with repeated content therefore needs less memory while it is
///   parsed. This also applies to values that are dropped later, such as the first value of a duplicate key,
///   and to the parts of a document that fails to parse: they stay in the cache.
/// * Sessions are thread-safe. Each call to [JsonSession#callbacks(Consumer)] is for one parse at a time.
@SuppressWarnings("unused")
public final class CachingJsonSessions {

    public static JsonSession create128() {
        return create(HashKind.K128);
    }

    public static JsonSession create256() {
        return create(HashKind.K256);
    }

    public static <H extends HashKind<H>> JsonSession create(H kind) {
        return create(kind, (Consumer<Object>) null);
    }

    public static <H extends HashKind<H>> JsonSession create(H kind, Consumer<Object> collisionHandler) {
        return create(kind, biConsumer(collisionHandler));
    }

    public static <H extends HashKind<H>> JsonSession create(
        H kind,
        Consumer<Object> collisionHandler,
        CachingSettings cachingSettings
    ) {
        return create(kind, biConsumer(collisionHandler), cachingSettings);
    }

    public static <H extends HashKind<H>> JsonSession create(H kind, BiConsumer<Hash<H>, Object> collisionHandler) {
        return create(kind, collisionHandler, null);
    }

    public static <H extends HashKind<H>> JsonSession create(H kind, CachingSettings cachingSettings) {
        return create(kind, (BiConsumer<Hash<H>, Object>) null, cachingSettings);
    }

    private CachingJsonSessions() {
    }

    private static <H extends HashKind<H>> BiConsumer<Hash<H>, Object> biConsumer(Consumer<Object> collisionHandler) {
        return collisionHandler == null
            ? null
            : (_, item) -> collisionHandler.accept(item);
    }

    private static <H extends HashKind<H>> JsonSession create(
        H kind,
        BiConsumer<Hash<H>, Object> collisionHandler,
        CachingSettings cachingSettings
    ) {
        return new CachingJsonSession<>(kind, cachingSettings, collisionHandler);
    }
}
