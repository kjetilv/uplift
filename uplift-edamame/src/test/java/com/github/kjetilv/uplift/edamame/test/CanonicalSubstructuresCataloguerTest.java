package com.github.kjetilv.uplift.edamame.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

import module java.base;

import com.github.kjetilv.uplift.edamame.CanonicalValue;
import com.github.kjetilv.uplift.edamame.Canonicalizer;
import com.github.kjetilv.uplift.edamame.Canonicalizers;
import com.github.kjetilv.uplift.edamame.HashedTree;
import com.github.kjetilv.uplift.edamame.KeyHandler;
import com.github.kjetilv.uplift.edamame.LeafHasher;
import com.github.kjetilv.uplift.edamame.PojoBytes;
import com.github.kjetilv.uplift.edamame.impl.CanonicalSubstructuresCataloguer;
import com.github.kjetilv.uplift.edamame.impl.RecursiveTreeHasher;
import com.github.kjetilv.uplift.edamame.impl.TreeHasher;
import com.github.kjetilv.uplift.hash.Hash;
import com.github.kjetilv.uplift.hash.HashBuilder;
import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.hash.HashKind.K128;
import org.junit.jupiter.api.Test;

class CanonicalSubstructuresCataloguerTest {
    @Test
    void testLeaf() {
        TreeHasher<K, K128> hasher = new RecursiveTreeHasher<>(
                () -> HashBuilder.forKind(HashKind.K128),
                KeyHandler.defaultHandler(),
                LeafHasher.create(HashKind.K128, PojoBytes.HASHCODE),
                HashKind.K128);
        var cataloguer = CanonicalSubstructuresCataloguer.<K, K128>create();
        Supplier<Object> newObject = () -> new BigDecimal("42");

        var cv1 = cataloguer.canonical(hasher.tree(newObject.get()));
        if (cv1 instanceof CanonicalValue.Leaf<K128>(var h1, var o1)) {
            var cv2 = cataloguer.canonical(hasher.tree(newObject.get()));
            if (cv2 instanceof CanonicalValue.Leaf<K128>(var h2, var o2)) {
                assertThat(h1).isEqualTo(h2);
                assertThat(o1).isSameAs(o2);
            } else {
                throw new IllegalStateException("Unexpected value: " + cv2);
            }
        } else {
            fail("Unexpected value: " + cv1);
        }
    }

    @Test
    void testMap() {
        TreeHasher<K, K128> hasher = new RecursiveTreeHasher<>(
                () -> HashBuilder.forKind(HashKind.K128),
                K::ey,
                LeafHasher.create(HashKind.K128, PojoBytes.HASHCODE),
                HashKind.K128);
        var cataloguer = CanonicalSubstructuresCataloguer.<K, K128>create();

        var key = copySupplier("foo");
        var val = copySupplier("bar");
        Supplier<Object> newObject = () -> Map.of(key.get(), val.get());

        var cv1 = cataloguer.canonical(hasher.tree(newObject.get()));
        if (cv1 instanceof CanonicalValue.Node<?, K128>(var h1, var m1)) {
            assertThat(m1.keySet()).allMatch(isK());
            var cv2 = cataloguer.canonical(hasher.tree(newObject.get()));
            if (cv2 instanceof CanonicalValue.Node<?, K128>(var h2, var m2)) {
                assertThat(h1).isEqualTo(h2);
                assertThat(m1).isSameAs(m2);
                assertThat(m2.keySet()).allMatch(isK());
                assertThat(firstKey(m1)).isSameAs(firstKey(m2));
                assertThat(firstKey(m1)).isSameAs(firstKey(m2));
            } else {
                fail("Unexpected value: " + cv2);
            }
        } else {
            fail("Unexpected value: " + cv1);
        }
    }

    @Test
    void equalMapStoredInTheMeantimeIsReused() {
        BOTH.forEach(assumeNoCollisions -> {
            Canonicalizer<String, K128> canonicalizer = Canonicalizers.canonicalizer(assumeNoCollisions);
            var first = new AtomicReference<CanonicalValue<K128>>();

            var second = canonicalizer.canonical(racingMap("x", () -> first.set(canonicalizer.canonical(map("x")))));

            assertThat(second).isInstanceOf(CanonicalValue.Node.class);
            assertThat(second.value()).isEqualTo(Map.of("k", "x"));
            assertThat(second.value()).isSameAs(first.get().value());
        });
    }

    @Test
    void equalListStoredInTheMeantimeIsReused() {
        BOTH.forEach(assumeNoCollisions -> {
            Canonicalizer<String, K128> canonicalizer = Canonicalizers.canonicalizer(assumeNoCollisions);
            var first = new AtomicReference<CanonicalValue<K128>>();

            var second = canonicalizer.canonical(racingList("x", () -> first.set(canonicalizer.canonical(list("x")))));

            assertThat(second).isInstanceOf(CanonicalValue.Nodes.class);
            assertThat(second.value()).isEqualTo(List.of("x"));
            assertThat(second.value()).isSameAs(first.get().value());
        });
    }

    @Test
    void differentMapStoredInTheMeantimeIsCollision() {
        Canonicalizer<String, K128> canonicalizer = Canonicalizers.canonicalizer();

        var second = canonicalizer.canonical(racingMap("x", () -> canonicalizer.canonical(map("y"))));

        assertThat(second).isEqualTo(new CanonicalValue.Collision<>(HASH, Map.of("k", "x")));
        assertThat(canonicalizer.canonical(map("y")).value()).isEqualTo(Map.of("k", "y"));
    }

    @Test
    void differentListStoredInTheMeantimeIsCollision() {
        Canonicalizer<String, K128> canonicalizer = Canonicalizers.canonicalizer();

        var second = canonicalizer.canonical(racingList("x", () -> canonicalizer.canonical(list("y"))));

        assertThat(second).isEqualTo(new CanonicalValue.Collision<>(HASH, List.of("x")));
        assertThat(canonicalizer.canonical(list("y")).value()).isEqualTo(List.of("y"));
    }

    /// Both collision settings
    private static final List<Boolean> BOTH = List.of(false, true);
    private static final LeafHasher<K128> LEAVES = LeafHasher.create(HashKind.K128);
    /// All maps and lists in the tests for races get this hash, so different values collide
    private static final Hash<K128> HASH = LEAVES.hash("same hash");

    private static HashedTree<String, K128> map(String value) {
        return new HashedTree.Node<>(HASH, Map.of("k", leaf(value)));
    }

    private static HashedTree<String, K128> list(String value) {
        return new HashedTree.Nodes<>(HASH, List.of(leaf(value)));
    }

    /// @param value Value in the map
    /// @param race  Runs when the entries are read. That is after the canonicalizer looks for a known value, and
    ///              before it stores the new one, so this does what another thread could do
    /// @return Map
    private static HashedTree<String, K128> racingMap(String value, Runnable race) {
        return new HashedTree.Node<>(HASH, new AbstractMap<>() {
            @Override
            public Set<Entry<String, HashedTree<String, K128>>> entrySet() {
                race.run();
                return Map.of("k", leaf(value)).entrySet();
            }
        });
    }

    /// @param value Element in the list
    /// @param race  See [#racingMap(String, Runnable)]
    /// @return List
    private static HashedTree<String, K128> racingList(String value, Runnable race) {
        return new HashedTree.Nodes<>(HASH, new AbstractList<>() {
            @Override
            public HashedTree<String, K128> get(int index) {
                race.run();
                return leaf(value);
            }

            @Override
            public int size() {
                return 1;
            }
        });
    }

    private static HashedTree<String, K128> leaf(String value) {
        return new HashedTree.Leaf<>(LEAVES.hash(value), value);
    }

    private static <T> Predicate<T> isK() {
        return K.class::isInstance;
    }

    private static Object firstKey(Map<?, Object> m1) {
        return m1.keySet().iterator().next();
    }

    @SuppressWarnings("StringOperationCanBeSimplified")
    private static Supplier<String> copySupplier(String original) {
        return () -> new String(original);
    }

    public record K(String k) {
        static K ey(Object o) {
            return new K(o.toString());
        }
    }
}
