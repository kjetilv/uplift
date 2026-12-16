package com.github.kjetilv.uplift.edamame.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import module java.base;

import com.github.kjetilv.uplift.edamame.CanonicalValue;
import com.github.kjetilv.uplift.edamame.Canonicalizer;
import com.github.kjetilv.uplift.edamame.Canonicalizers;
import com.github.kjetilv.uplift.edamame.HashedTree;
import com.github.kjetilv.uplift.edamame.KeyHandler;
import com.github.kjetilv.uplift.edamame.LeafHasher;
import com.github.kjetilv.uplift.edamame.StructureHashes;
import com.github.kjetilv.uplift.hash.HashBuilder;
import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.hash.HashKind.K128;
import org.junit.jupiter.api.Test;

/// [Canonical parts][HashedTree.Canonical] of a tree must give the same hashes and values as the parts they
/// replace.
class CanonicalPartsTest {
    @Test
    void canonicalChildrenGiveSameValueAsFullTree() {
        BOTH.forEach(CanonicalPartsTest::canonicalChildrenGiveSameValueAsFullTree);
    }

    @Test
    void knownTreeWithCanonicalChildrenGivesKnownValue() {
        BOTH.forEach(CanonicalPartsTest::knownTreeWithCanonicalChildrenGivesKnownValue);
    }

    @Test
    void canonicalIsPassedThrough() {
        Canonicalizer<String, K128> canonicalizer = Canonicalizers.canonicalizer(false);
        var canonical = canonicalizer.canonical(childA());

        assertThat(canonicalizer.canonical(new HashedTree.Canonical<>(canonical)))
                .isSameAs(canonical);
        assertThat(new HashedTree.Canonical<String, K128>(canonical).unwrap()).isSameAs(canonical.value());
    }

    @Test
    void collisionIsNotCanonical() {
        Canonicalizer<String, K128> canonicalizer = Canonicalizers.canonicalizer(false);
        canonicalizer.canonical(leaf("a"));

        var collision = canonicalizer.canonical(new HashedTree.Leaf<>(LEAVES.hash("a"), "b"));

        assertThat(collision).isInstanceOf(CanonicalValue.Collision.class);
        assertThatThrownBy(() -> new HashedTree.Canonical<String, K128>(collision))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /// Both collision settings
    private static final List<Boolean> BOTH = List.of(false, true);
    private static final LeafHasher<K128> LEAVES = LeafHasher.create(HashKind.K128);
    private static final KeyHandler<String> KEYS = KeyHandler.defaultHandler();

    private static void canonicalChildrenGiveSameValueAsFullTree(boolean assumeNoCollisions) {
        var full =
                Canonicalizers.<String, K128>canonicalizer(assumeNoCollisions).canonical(tree());

        Canonicalizer<String, K128> canonicalizer = Canonicalizers.canonicalizer(assumeNoCollisions);
        var a = canonicalizer.canonical(childA());
        var c = canonicalizer.canonical(childC());
        var early = map(Map.of("a", new HashedTree.Canonical<>(a), "c", new HashedTree.Canonical<>(c)));

        assertThat(early.hash()).isEqualTo(tree().hash());
        var canonical = canonicalizer.canonical(early);
        assertThat(canonical.value()).isEqualTo(full.value());
        assertThat(((Map<?, ?>) canonical.value()).get("a")).isSameAs(a.value());
        assertThat(((Map<?, ?>) canonical.value()).get("c")).isSameAs(c.value());
    }

    private static void knownTreeWithCanonicalChildrenGivesKnownValue(boolean assumeNoCollisions) {
        Canonicalizer<String, K128> canonicalizer = Canonicalizers.canonicalizer(assumeNoCollisions);
        var known = canonicalizer.canonical(tree());

        var early = map(Map.of(
                "a", new HashedTree.Canonical<>(canonicalizer.canonical(childA())),
                "c", new HashedTree.Canonical<>(canonicalizer.canonical(childC()))));

        assertThat(canonicalizer.canonical(early).value()).isSameAs(known.value());
    }

    /// `{ "a": { "b": "x" }, "c": [ "x", 1 ] }`
    private static HashedTree<String, K128> tree() {
        return map(Map.of("a", childA(), "c", childC()));
    }

    private static HashedTree<String, K128> childA() {
        return map(Map.of("b", leaf("x")));
    }

    private static HashedTree<String, K128> childC() {
        return list(List.of(leaf("x"), leaf(1L)));
    }

    private static HashedTree<String, K128> leaf(Object value) {
        return new HashedTree.Leaf<>(LEAVES.hash(value), value);
    }

    private static HashedTree<String, K128> map(Map<String, HashedTree<String, K128>> map) {
        return new HashedTree.Node<>(StructureHashes.map(HashBuilder.forKind(HashKind.K128), map, KEYS), map);
    }

    private static HashedTree<String, K128> list(List<HashedTree<String, K128>> list) {
        return new HashedTree.Nodes<>(StructureHashes.list(HashBuilder.forKind(HashKind.K128), list), list);
    }
}
