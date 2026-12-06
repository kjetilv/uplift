package com.github.kjetilv.uplift.json.mame.impl;

import com.github.kjetilv.uplift.edamame.*;
import com.github.kjetilv.uplift.hash.Hash;
import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.Token;
import com.github.kjetilv.uplift.json.mame.CachingSettings;
import com.github.kjetilv.uplift.util.Bytes;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/// A [JSON session][JsonSession] that shares equal values between parses. Create it with
/// [com.github.kjetilv.uplift.json.mame.CachingJsonSessions].
public final class CachingJsonSession<H extends HashKind<H>> implements JsonSession {

    private final HashStrategy<H> hashStrategy;

    private final Canonicalizer<String, H> canonicalizer;

    /// Called on collisions. If null, a collision throws [IllegalStateException]. See [ValueClimber].
    private final BiConsumer<Hash<H>, Object> collisionHandler;

    private final boolean collisionChecks;

    private final KeyHandler<String> keyHandler = new StringHandler();

    /// @param kind             Hash kind
    /// @param cachingSettings  Settings, null means the defaults
    /// @param collisionHandler Called on collisions, null means that a collision throws
    public CachingJsonSession(
        H kind,
        CachingSettings cachingSettings,
        BiConsumer<Hash<H>, Object> collisionHandler
    ) {
        this(kind, cachingSettings, collisionHandler, LeafHasher.create(kind, PojoBytes.UNSUPPORTED));
    }

    /// @param kind             Hash kind
    /// @param cachingSettings  Settings, null means the defaults
    /// @param collisionHandler Called on collisions, null means that a collision throws
    /// @param leafHasher       Hashes leaf values. Tests use this to cause collisions.
    public CachingJsonSession(
        H kind,
        CachingSettings cachingSettings,
        BiConsumer<Hash<H>, Object> collisionHandler,
        LeafHasher<H> leafHasher
    ) {
        this.collisionHandler = collisionHandler;
        this.collisionChecks = cachingSettings == null || !cachingSettings.collisionsNeverHappen();
        this.canonicalizer = Canonicalizers.canonicalizer(!collisionChecks);
        this.hashStrategy = new DefaultHashStrategy<>(
            kind,
            Objects.requireNonNull(leafHasher, "leafHasher"),
            preserveNull(cachingSettings)
        );
    }

    @Override
    public Callbacks callbacks(Consumer<Object> onDone) {
        return new ValueClimber<>(
            hashStrategy,
            canonicalizer,
            keyHandler,
            onDone,
            collisionHandler
        );
    }

    private static boolean preserveNull(CachingSettings cachingSettings) {
        return cachingSettings != null && cachingSettings.preserveNulls();
    }

    /// Keys are the names of [field tokens][Token.Field]. The parser already reuses tokens for repeated names,
    /// so the names need no cache. The bytes of each name are kept for the session, for map hashing.
    private static final class StringHandler implements KeyHandler<String> {

        private final Map<String, Bytes> keyBytes = new ConcurrentHashMap<>();

        @Override
        public Bytes bytes(String key) {
            var bytes = keyBytes.get(key);
            return bytes != null ? bytes : keyBytes.computeIfAbsent(key, Bytes::from);
        }

        @Override
        public String normalize(Object key) {
            return key instanceof Token.Field field ? field.value() : key.toString();
        }
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" +
               (!collisionChecks ? "noCollisionChecks"
                   : collisionHandler == null ? "collisionsThrow"
                       : "collisionHandler:" + collisionHandler) +
               " strategy:" + hashStrategy +
               "]";
    }
}
