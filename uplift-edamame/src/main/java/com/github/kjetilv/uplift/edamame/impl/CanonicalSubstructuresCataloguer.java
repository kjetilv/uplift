package com.github.kjetilv.uplift.edamame.impl;

import static com.github.kjetilv.uplift.util.Collectioons.transformList;
import static com.github.kjetilv.uplift.util.Maps.transformMap;

import module java.base;

import com.github.kjetilv.uplift.edamame.CanonicalValue;
import com.github.kjetilv.uplift.edamame.CanonicalValue.Collision;
import com.github.kjetilv.uplift.edamame.CanonicalValue.Leaf;
import com.github.kjetilv.uplift.edamame.Canonicalizer;
import com.github.kjetilv.uplift.edamame.HashedTree;
import com.github.kjetilv.uplift.edamame.HashedTree.Node;
import com.github.kjetilv.uplift.edamame.HashedTree.Nodes;
import com.github.kjetilv.uplift.hash.Hash;
import com.github.kjetilv.uplift.hash.HashKind;

/// Canonicalizes [hashed trees][HashedTree], progressively storing and resolving shared substructures
/// as they appear.
///
/// This class ought to be thread-safe, as it only appends to [concurrent maps][ConcurrentMap].
///
/// @param <K>
public final class CanonicalSubstructuresCataloguer<K, H extends HashKind<H>> implements Canonicalizer<K, H> {
    public static <MK, K extends HashKind<K>> Canonicalizer<MK, K> create() {
        return new CanonicalSubstructuresCataloguer<>();
    }

    private final Map<Hash<H>, Map<K, Object>> maps = new ConcurrentHashMap<>();
    private final Map<Hash<H>, List<Object>> lists = new ConcurrentHashMap<>();
    private final Map<Hash<H>, Object> leaves = new ConcurrentHashMap<>();
    private final boolean noCollisions;
    private final boolean checkCollisions;

    CanonicalSubstructuresCataloguer(boolean noCollisions) {
        this.noCollisions = noCollisions;
        this.checkCollisions = !noCollisions;
    }

    private CanonicalSubstructuresCataloguer() {
        this(false);
    }

    @Override
    public CanonicalValue<H> canonical(HashedTree<K, H> hashedTree) {
        return switch (hashedTree) {
            case Node<K, H>(var hash, var map) -> canonicalNodeOrCollision(hashedTree, hash, map);
            case Nodes<K, H>(var hash, var list) -> canonicalNodesOrCollision(hashedTree, hash, list);
            case HashedTree.Leaf<?, H>(var hash, var leaf) -> canonicalLeafOrCollision(hash, leaf);
            case HashedTree.Null<?, H>(var kind) -> CanonicalValue.Null.instanceFor(kind);
            case HashedTree.Canonical<?, H>(var canonical) -> canonical;
        };
    }

    private CanonicalValue<H> canonicalNodeOrCollision(
            HashedTree<K, H> hashedTree, Hash<H> hash, Map<K, HashedTree<K, H>> map) {
        var value = maps.get(hash);
        if (noCollisions && value != null || checkCollisions && sameAs(value, hashedTree)) {
            return new CanonicalValue.Node<>(hash, value);
        }
        var canonicalNode = transformMap(map, this::canonical);
        if (checkCollisions) {
            var collision = foundCollision(canonicalNode.values());
            if (collision != null) {
                return collision;
            }
        }
        var compactedForm = compactForm(canonicalNode);
        Function<Map<K, Object>, CanonicalValue<H>> wrap = canonical -> new CanonicalValue.Node<>(hash, canonical);
        return canonicalizedStructureOrCollision(compactedForm, hash, maps, value, wrap);
    }

    private CanonicalValue<H> canonicalNodesOrCollision(
            HashedTree<K, H> hashedTree, Hash<H> hash, List<HashedTree<K, H>> list) {
        var value = lists.get(hash);
        if (noCollisions && value != null || checkCollisions && sameAs(value, hashedTree)) {
            return new CanonicalValue.Nodes<>(hash, value);
        }
        var canonicalNodes = transformList(list, this::canonical);
        if (checkCollisions) {
            var collision = foundCollision(canonicalNodes);
            if (collision != null) {
                return collision;
            }
        }
        var valueList = transformList(canonicalNodes, CanonicalValue::value);
        Function<List<Object>, CanonicalValue<H>> wrap = canonical -> new CanonicalValue.Nodes<>(hash, canonical);
        return canonicalizedStructureOrCollision(valueList, hash, lists, value, wrap);
    }

    private CanonicalValue<H> canonicalLeafOrCollision(Hash<H> hash, Object leaf) {
        Object existing = leaves.putIfAbsent(hash, leaf);
        if (existing == null) {
            return new Leaf<>(hash, leaf);
        }
        if (noCollisions || existing.equals(leaf)) {
            return new Leaf<>(hash, existing);
        }
        return new Collision<>(hash, leaf);
    }

    private <T> CanonicalValue<H> canonicalizedStructureOrCollision(
            T value, Hash<H> hash, Map<Hash<H>, T> hashed, T existing, Function<T, CanonicalValue<H>> wrap) {
        // Another thread may have stored a value since we looked, and that value needs the same checks
        var known = existing == null ? hashed.putIfAbsent(hash, value) : existing;
        if (known == null) {
            return wrap.apply(value);
        }
        if (noCollisions || known.equals(value)) {
            return wrap.apply(known);
        }
        return new Collision<>(hash, value);
    }

    private boolean sameEntries(Map<?, ?> known, Map<K, HashedTree<K, H>> map) {
        for (var entry : map.entrySet()) {
            var value = known.get(entry.getKey());
            if (value == null && !known.containsKey(entry.getKey()) || !sameAs(value, entry.getValue())) {
                return false;
            }
        }
        return true;
    }

    private boolean sameElements(List<?> known, List<HashedTree<K, H>> list) {
        for (var i = 0; i < list.size(); i++) {
            if (!sameAs(known.get(i), list.get(i))) {
                return false;
            }
        }
        return true;
    }

    /// Compares a known canonical value with a hashed tree, without building anything. Used to confirm that a
    /// tree with a known hash is equal to the known value, and not a hash collision.
    ///
    /// @param canonical Known canonical value: map, list, leaf or null
    /// @param tree      Hashed tree
    /// @return true iff equal
    private boolean sameAs(Object canonical, HashedTree<K, H> tree) {
        return switch (tree) {
            case Node<K, H>(_, var map) ->
                canonical instanceof Map<?, ?> known && known.size() == map.size() && sameEntries(known, map);
            case Nodes<K, H>(_, var list) ->
                canonical instanceof List<?> known && known.size() == list.size() && sameElements(known, list);
            case HashedTree.Leaf<?, H>(_, var value) -> value.equals(canonical);
            case HashedTree.Null<?, H> _ -> canonical == null;
            case HashedTree.Canonical<?, H>(var known) ->
                canonical == known.value() || Objects.equals(canonical, known.value());
        };
    }

    private Collision<H> foundCollision(Iterable<CanonicalValue<H>> values) {
        for (var value : values) {
            if (value instanceof Collision<H> collision) {
                // Yes, at least one
                return collision;
            }
        }
        // No collisions
        return null;
    }

    /// Stores a map in compact form, without one entry object per entry, unless it holds a null value, which
    /// the compact form does not allow.
    ///
    /// @param map Canonical values by key
    /// @return Immutable map of the values
    @SuppressWarnings("unchecked")
    private static <K, H extends HashKind<H>> Map<K, Object> compactForm(Map<K, CanonicalValue<H>> map) {
        var entries = new Map.Entry[map.size()];
        var i = 0;
        for (var entry : map.entrySet()) {
            var value = entry.getValue().value();
            if (value == null) {
                return transformMap(map, CanonicalValue::value);
            }
            entries[i++] = Map.entry(entry.getKey(), value);
        }
        return Map.ofEntries(entries);
    }
}
