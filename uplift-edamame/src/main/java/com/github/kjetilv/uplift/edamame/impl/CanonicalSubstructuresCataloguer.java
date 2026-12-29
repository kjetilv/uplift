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

    CanonicalSubstructuresCataloguer(boolean noCollisions) {
        this.noCollisions = noCollisions;
    }

    private CanonicalSubstructuresCataloguer() {
        this(false);
    }

    @Override
    public CanonicalValue<H> canonical(HashedTree<K, H> hashedTree) {
        return switch (hashedTree) {
            case Node<K, H>(var hash, var map) -> {
                var value = maps.get(hash);
                if (reuseCanonicalStructure(hashedTree, value)) {
                    yield new CanonicalValue.Node<>(hash, value);
                }
                var canonicalNode = transformMap(map, this::canonical);
                var collision = collision(canonicalNode.values());
                if (collision != null) {
                    yield collision;
                }
                yield canonicalizedOrCollision(
                        compactForm(canonicalNode),
                        hash,
                        maps,
                        value,
                        canonicalizable -> new CanonicalValue.Node<>(hash, canonicalizable));
            }
            case Nodes<K, H>(var hash, var list) -> {
                var value = lists.get(hash);
                if (reuseCanonicalStructure(hashedTree, value)) {
                    yield new CanonicalValue.Nodes<>(hash, value);
                }
                var canonicalNodes = transformList(list, this::canonical);
                var collision = collision(canonicalNodes);
                if (collision != null) {
                    yield collision;
                }
                yield canonicalizedOrCollision(
                        transformList(canonicalNodes, CanonicalValue::value),
                        hash,
                        lists,
                        value,
                        canonicalizable -> new CanonicalValue.Nodes<>(hash, canonicalizable));
            }
            case HashedTree.Leaf<?, H>(var hash, var leaf) -> {
                var value = leaves.get(hash);
                if (value == null || !(noCollisions || value.equals(leaf))) {
                    yield canonicalizedOrCollision(
                            leaf, hash, leaves, value, canonicalizable -> new Leaf<>(hash, canonicalizable));
                }
                yield new Leaf<>(hash, value);
            }
            case HashedTree.Null<?, H>(var kind) -> CanonicalValue.Null.instanceFor(kind);
            case HashedTree.Canonical<?, H>(var canonical) -> canonical;
        };
    }

    private boolean reuseCanonicalStructure(HashedTree<K, H> hashedTree, Object existing) {
        if (noCollisions) {
            // The existing value is the same as our tree, because collisions don't happen.
            return existing != null;
        }
        // Verify that the hashed tree actually is the same
        return sameAs(existing, hashedTree);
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

    /// Are there any collisions detected?
    private Collision<H> collision(Iterable<CanonicalValue<H>> values) {
        if (noCollisions) {
            // No, because collisions don't happen
            return null;
        }
        for (var value : values) {
            if (value instanceof Collision<H> collision) {
                // Yes, at least one
                return collision;
            }
        }
        // No collisions
        return null;
    }

    private <T> CanonicalValue<H> canonicalizedOrCollision(
            T value, Hash<H> hash, Map<Hash<H>, T> canonicals, T existing, Function<T, CanonicalValue<H>> wrap) {
        // Another thread may have stored a value since we looked, and that value needs the same checks
        var known = existing == null ? canonicals.putIfAbsent(hash, value) : existing;
        if (known == null) {
            return wrap.apply(value);
        }
        if (noCollisions || known.equals(value)) {
            return wrap.apply(known);
        }
        return new Collision<>(hash, value);
    }

    /// Stores a map in compact form, without one entry object per entry, unless it holds a null value, which
    /// the compact form does not allow.
    ///
    /// @param node Canonical values by key
    /// @return Immutable map of the values
    @SuppressWarnings("unchecked")
    private static <K, H extends HashKind<H>> Map<K, Object> compactForm(Map<K, CanonicalValue<H>> node) {
        var entries = new Map.Entry[node.size()];
        var i = 0;
        for (var entry : node.entrySet()) {
            var value = entry.getValue().value();
            if (value == null) {
                return transformMap(node, CanonicalValue::value);
            }
            entries[i++] = Map.entry(entry.getKey(), value);
        }
        return Map.ofEntries(entries);
    }
}
