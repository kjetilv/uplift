package com.github.kjetilv.uplift.json.mame.impl;

import com.github.kjetilv.uplift.edamame.Canonicalizer;
import com.github.kjetilv.uplift.edamame.Canonicalizers;
import com.github.kjetilv.uplift.edamame.KeyHandler;
import com.github.kjetilv.uplift.edamame.LeafHasher;
import com.github.kjetilv.uplift.edamame.PojoBytes;
import com.github.kjetilv.uplift.hash.Hash;
import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.io.Token;
import com.github.kjetilv.uplift.json.mame.MemoizingSettings;
import com.github.kjetilv.uplift.util.Bytes;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/// A [JSON session][ReadSession] that shares equal values between parses. Create it with
/// [com.github.kjetilv.uplift.json.mame.MemoizingJsonSessions].
public final class MemoizingReadSession<H extends HashKind<H>> implements ReadSession {
    private final Canonicalizer<String, H> canonicalizer;
    /// Called on collisions. If null, a collision throws [IllegalStateException]. See [ValueClimber].
    private final BiConsumer<Hash<H>, Object> collisionHandler;
    private final HashStrategy<H> hashStrategy;
    private final KeyHandler<String> keyHandler = new StringHandler();
    private final boolean collisionsNeverHappen;

    /// @param kind             Hash kind
    /// @param memoizingSettings  Settings, null means the defaults
    /// @param collisionHandler Called on collisions, null means that a collision throws
    public MemoizingReadSession(
            H kind, MemoizingSettings memoizingSettings, BiConsumer<Hash<H>, Object> collisionHandler) {
        this(kind, memoizingSettings, collisionHandler, LeafHasher.create(kind, PojoBytes.UNSUPPORTED));
    }

    /// @param kind             Hash kind
    /// @param memoizingSettings  Settings, null means the defaults
    /// @param collisionHandler Called on collisions, null means that a collision throws
    /// @param leafHasher       Hashes leaf values. Tests use this to cause collisions.
    public MemoizingReadSession(
            H kind,
            MemoizingSettings memoizingSettings,
            BiConsumer<Hash<H>, Object> collisionHandler,
            LeafHasher<H> leafHasher) {
        this.collisionHandler = collisionHandler;
        var settings = memoizingSettings == null ? MemoizingSettings.DEFAULT : memoizingSettings;
        this.collisionsNeverHappen = settings.collisionsNeverHappen();
        this.canonicalizer = Canonicalizers.canonicalizer(collisionsNeverHappen);
        this.hashStrategy = new DefaultHashStrategy<>(
                kind, Objects.requireNonNull(leafHasher, "leafHasher"), settings.preserveNulls());
    }

    @Override
    public Callbacks callbacks(Consumer<Object> onDone) {
        return new ValueClimber<>(hashStrategy, canonicalizer, keyHandler, onDone, collisionHandler);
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
        return getClass().getSimpleName() + "["
                + (collisionsNeverHappen
                        ? "noCollisionChecks"
                        : collisionHandler == null ? "collisionsThrow" : "collisionHandler:" + collisionHandler)
                + " strategy:"
                + hashStrategy + "]";
    }
}
