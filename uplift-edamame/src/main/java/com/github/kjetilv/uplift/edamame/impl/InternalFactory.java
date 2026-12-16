package com.github.kjetilv.uplift.edamame.impl;

import static java.util.Objects.requireNonNull;

import com.github.kjetilv.uplift.edamame.Canonicalizer;
import com.github.kjetilv.uplift.edamame.KeyHandler;
import com.github.kjetilv.uplift.edamame.LeafHasher;
import com.github.kjetilv.uplift.edamame.MapsMemoizer;
import com.github.kjetilv.uplift.edamame.PojoBytes;
import com.github.kjetilv.uplift.hash.HashBuilder;
import com.github.kjetilv.uplift.hash.HashKind;

public final class InternalFactory {
    public static <K, H extends HashKind<H>> Canonicalizer<K, H> canonicalizer(boolean assumeNoCollisions) {
        return new CanonicalSubstructuresCataloguer<>(assumeNoCollisions);
    }

    /// @param pojoBytes Pojo bytes
    /// @return Map memoizer
    public static <I, K, H extends HashKind<H>> MapsMemoizer<I, K> create(H kind, PojoBytes pojoBytes) {
        return create(null, null, kind, pojoBytes);
    }

    /// @param <I>        Id type
    /// @param <K>        Key type
    /// @param keyHandler Key handler, null means default behaviour
    /// @return Map memoizer
    public static <I, K, H extends HashKind<H>> MapsMemoizer<I, K> create(KeyHandler<K> keyHandler, H kind) {
        return create(keyHandler, kind, null);
    }

    /// @param keyHandler Key handler, null means default behaviour
    /// @param pojoBytes  Pojo bytes
    /// @return Map memoizer
    public static <I, K, H extends HashKind<H>> MapsMemoizer<I, K> create(
            KeyHandler<K> keyHandler, H kind, PojoBytes pojoBytes) {
        return create(keyHandler, null, kind, pojoBytes);
    }

    /// @param <I>        Id type
    /// @param <K>        Key type
    /// @param <H>        Hash kind
    /// @param keyHandler Key handler, null means default behaviour
    /// @param leafHasher Leaf hasher, for testing purposes
    /// @return Map memoizer
    public static <I, K, H extends HashKind<H>> MapsMemoizer<I, K> create(
            KeyHandler<K> keyHandler, LeafHasher<H> leafHasher, H kind, PojoBytes pojoBytes) {
        requireNonNull(kind, "kind");
        var treeHasher = mapHasher(kind, keyHandler, leafHasher, pojoBytes);
        Canonicalizer<K, H> canonicalValues = CanonicalSubstructuresCataloguer.create();
        return new MapsMemoizerImpl<>(treeHasher, canonicalValues);
    }

    public static <H extends HashKind<H>> LeafHasher<H> leafHasher(H kind, PojoBytes pojoBytes) {
        return LeafHasher.create(kind, pojoBytes);
    }

    private InternalFactory() {}

    private static <K> KeyHandler<K> getCanonicalKeys(KeyHandler<K> handler) {
        return new CanonicalKeysCataloguer<>(handler == null ? KeyHandler.defaultHandler() : handler);
    }

    private static <K, H extends HashKind<H>> TreeHasher<K, H> mapHasher(
            H kind, KeyHandler<K> keyHandler, LeafHasher<H> leafHasher, PojoBytes pojoBytes) {
        requireNonNull(kind, "kind");
        return new RecursiveTreeHasher<>(
                () -> HashBuilder.forKind(kind),
                getCanonicalKeys(keyHandler),
                leafHasher == null ? leafHasher(kind, pojoBytes) : leafHasher,
                kind);
    }
}
