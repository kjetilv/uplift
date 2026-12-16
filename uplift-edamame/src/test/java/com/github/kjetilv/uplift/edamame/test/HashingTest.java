package com.github.kjetilv.uplift.edamame.test;

import static com.github.kjetilv.uplift.hash.HashKind.K128;
import static org.assertj.core.api.Assertions.assertThat;

import module java.base;

import com.github.kjetilv.uplift.edamame.Canonicalizer;
import com.github.kjetilv.uplift.edamame.Canonicalizers;
import com.github.kjetilv.uplift.edamame.KeyHandler;
import com.github.kjetilv.uplift.edamame.LeafHasher;
import com.github.kjetilv.uplift.edamame.MapsMemoizers;
import com.github.kjetilv.uplift.edamame.PojoBytes;
import com.github.kjetilv.uplift.edamame.impl.RecursiveTreeHasher;
import com.github.kjetilv.uplift.edamame.impl.TreeHasher;
import com.github.kjetilv.uplift.hash.HashBuilder;
import com.github.kjetilv.uplift.hash.HashKind.K128;
import com.github.kjetilv.uplift.util.Bytes;
import org.junit.jupiter.api.Test;

/// Hash invariants: equal values must hash equal, different values must hash different.
class HashingTest {
    @Test
    void mapAndListHashDiffer() {
        assertThat(hash(Map.of("", "x"))).isNotEqualTo(hash(List.of("x")));
    }

    @Test
    void emptyMapEmptyListAndNullHashDiffer() {
        assertThat(Stream.of(hash(Map.of()), hash(List.of()), hash(null))
                        .distinct()
                        .count())
                .isEqualTo(3L);
    }

    @Test
    void noCollisionsCanonicalizerKeepsMapAndListApart() {
        var canonicalizer = noCollisionsCanonicalizer();
        canonicalizer.canonical(TREE_HASHER.tree(Map.of("k", Map.of("", "x"))));

        var second = canonicalizer
                .canonical(TREE_HASHER.tree(Map.of("k", List.of("x"))))
                .value();

        assertThat(second).isEqualTo(Map.of("k", List.of("x")));
    }

    @Test
    void equalTemporalsHashEqual() {
        List<Supplier<Object>> temporals = List.of(
                () -> Instant.parse("2024-01-01T12:00:00.000000001Z"),
                () -> LocalDate.of(2024, 1, 1),
                () -> JapaneseDate.of(2024, 1, 1),
                () -> LocalDateTime.of(2024, 1, 1, 12, 0, 0, 1),
                () -> ZonedDateTime.parse("2024-01-01T12:00:00.000000001+01:00[Europe/Oslo]"),
                () -> OffsetTime.of(12, 0, 0, 1, ZoneOffset.ofHours(1)),
                () -> OffsetDateTime.parse("2024-01-01T12:00:00.000000001+01:00"),
                () -> Year.of(2024),
                () -> YearMonth.of(2024, 12),
                () -> MonthDay.of(12, 31),
                () -> JapaneseEra.REIWA,
                () -> LocalTime.of(12, 0, 0, 1));
        temporals.forEach(temporal -> {
            var one = temporal.get();
            var other = temporal.get();
            assertThat(one).isEqualTo(other);
            assertThat(LEAF_HASHER.hash(one)).as("%s", one).isEqualTo(LEAF_HASHER.hash(other));
        });
    }

    @Test
    void zoneIdIsHashed() {
        assertDifferentHashes(
                ZonedDateTime.parse("2024-01-01T12:00+01:00[Europe/Oslo]"),
                ZonedDateTime.parse("2024-01-01T12:00+01:00"));
    }

    @Test
    void monthDayHashesDiffer() {
        assertDifferentHashes(MonthDay.of(1, 13), MonthDay.of(2, 1));
    }

    @Test
    void localDateTimeNanosAreHashed() {
        assertDifferentHashes(LocalDateTime.of(2024, 1, 1, 0, 0), LocalDateTime.of(2024, 1, 1, 0, 0, 0, 1));
    }

    @Test
    void offsetTimeNanosAreHashed() {
        assertDifferentHashes(OffsetTime.of(12, 0, 0, 0, ZoneOffset.UTC), OffsetTime.of(12, 0, 0, 1, ZoneOffset.UTC));
    }

    @Test
    void zonedDateTimeZoneIsHashed() {
        assertDifferentHashes(ZonedDateTime.parse("2024-01-01T12:00Z"), ZonedDateTime.parse("2024-01-01T13:00+01:00"));
    }

    @Test
    void offsetDateTimeOffsetIsHashed() {
        assertDifferentHashes(
                OffsetDateTime.parse("2024-01-01T12:00Z"), OffsetDateTime.parse("2024-01-01T13:00+01:00"));
    }

    @Test
    void chronologyIsHashed() {
        var isoDate = LocalDate.of(2024, 1, 1);
        assertDifferentHashes(isoDate, JapaneseDate.from(isoDate));
    }

    @Test
    void eraTypeIsHashed() {
        assertDifferentHashes(IsoEra.CE, JapaneseEra.SHOWA);
    }

    @Test
    void noCollisionsCanonicalizerKeepsNanos() {
        var canonicalizer = noCollisionsCanonicalizer();
        canonicalizer.canonical(TREE_HASHER.tree(Map.of("t", LocalDateTime.of(2024, 1, 1, 0, 0, 0, 1))));

        var second = canonicalizer
                .canonical(TREE_HASHER.tree(Map.of("t", LocalDateTime.of(2024, 1, 1, 0, 0))))
                .value();

        assertThat(second).isEqualTo(Map.of("t", LocalDateTime.of(2024, 1, 1, 0, 0)));
    }

    @Test
    void pojoClassIsHashed() {
        assertDifferentHashes(new Left("x"), new Right("x"));
    }

    @Test
    void pojoClassIsHashedWithHashCodeBytes() {
        var hashCodeHasher = LeafHasher.create(K128, PojoBytes.HASHCODE);
        assertThat(new Left("x").hashCode()).isEqualTo(new Right("x").hashCode());
        assertThat(hashCodeHasher.hash(new Left("x"))).isNotEqualTo(hashCodeHasher.hash(new Right("x")));
    }

    @Test
    void equalPojosHashEqual() {
        assertThat(LEAF_HASHER.hash(new Left("x"))).isEqualTo(LEAF_HASHER.hash(new Left("x")));
    }

    @Test
    void keyOrderDoesNotAffectHash() {
        var random = new Random(42);
        IntStream.range(0, 200).forEach(_ -> {
            var keys = new ArrayList<>(FIELDS.subList(0, 5 + random.nextInt(FIELDS.size() - 5)));
            var ordered = map(keys);
            Collections.shuffle(keys, random);
            var shuffled = map(keys);

            assertThat(hash(shuffled))
                    .as("hash of %s vs %s", ordered.keySet(), shuffled.keySet())
                    .isEqualTo(hash(ordered));
        });
    }

    @Test
    void keyOrderDoesNotAffectHashWhenKeyBytesAreEqual() {
        TreeHasher<String, K128> sameBytesHasher = new RecursiveTreeHasher<>(
                () -> HashBuilder.forKind(K128),
                new KeyHandler<>() {
                    @Override
                    public Bytes bytes(String key) {
                        return Bytes.from("same");
                    }

                    @Override
                    public String normalize(Object key) {
                        return key.toString();
                    }
                },
                LEAF_HASHER,
                K128);
        var keys = List.of("AaAa", "AaBB", "BBAa", "BBBB");

        assertThat(sameBytesHasher.tree(map(keys)).hash())
                .isEqualTo(sameBytesHasher.tree(map(keys.reversed())).hash());
    }

    @Test
    void keyOrderDoesNotAffectSharing() {
        var memoizer = MapsMemoizers.<Long, K128>create(K128);
        var first = new LinkedHashMap<String, Object>();
        first.put("Aa", 1);
        first.put("BB", 2);
        var second = new LinkedHashMap<String, Object>();
        second.put("BB", 2);
        second.put("Aa", 1);

        memoizer.put(1L, first);
        memoizer.put(2L, second);

        assertThat(memoizer.get(2L)).isSameAs(memoizer.get(1L));
    }

    @Test
    void otherNumberClassIsHashed() {
        var atomicInteger = new AtomicInteger(5);
        var atomicLong = new AtomicLong(5);
        assertThat(atomicInteger.toString()).isEqualTo(atomicLong.toString());
        assertDifferentHashes(atomicInteger, atomicLong);
    }

    @Test
    void equalFloatNaNsHashEqual() {
        var nan = Float.intBitsToFloat(0x7fc00001);
        assertThat(Float.valueOf(nan)).isEqualTo(Float.valueOf(Float.NaN));
        assertThat(LEAF_HASHER.hash(nan)).isEqualTo(LEAF_HASHER.hash(Float.NaN));
    }

    @Test
    void signedZerosHashDifferent() {
        assertDifferentHashes(0.0d, -0.0d);
        assertDifferentHashes(0.0f, -0.0f);
    }

    @Test
    void minValuesAndZeroHashDifferent() {
        assertDifferentHashes(0L, Long.MIN_VALUE);
        assertDifferentHashes(0, Integer.MIN_VALUE);
    }

    @Test
    void longsAroundCacheBoundsHashDifferent() {
        var longs = LongStream.concat(
                        LongStream.rangeClosed(-20_000, 20_000),
                        LongStream.of(Long.MIN_VALUE, Long.MIN_VALUE + 1, Long.MAX_VALUE))
                .boxed()
                .toList();
        assertThat(longs.stream().map(LEAF_HASHER::hash).distinct().count()).isEqualTo(longs.size());
    }

    @Test
    void intsAroundCacheBoundsHashDifferent() {
        var ints = IntStream.concat(
                        IntStream.rangeClosed(-20_000, 20_000),
                        IntStream.of(Integer.MIN_VALUE, Integer.MIN_VALUE + 1, Integer.MAX_VALUE))
                .boxed()
                .toList();
        assertThat(ints.stream().map(LEAF_HASHER::hash).distinct().count()).isEqualTo(ints.size());
    }

    @Test
    void allShortsHashDifferent() {
        var shorts = IntStream.rangeClosed(Short.MIN_VALUE, Short.MAX_VALUE)
                .mapToObj(i -> (short) i)
                .toList();
        assertThat(shorts.stream().map(LEAF_HASHER::hash).distinct().count()).isEqualTo(shorts.size());
    }

    @Test
    void allBytesHashDifferent() {
        var bytes = IntStream.rangeClosed(Byte.MIN_VALUE, Byte.MAX_VALUE)
                .mapToObj(i -> (byte) i)
                .toList();
        assertThat(bytes.stream().map(LEAF_HASHER::hash).distinct().count()).isEqualTo(bytes.size());
    }

    @Test
    void negativeTemporalFieldsHashEqual() {
        List<Supplier<Object>> temporals = List.of(
                () -> LocalDate.of(1960, 1, 1),
                () -> LocalDateTime.of(1960, 1, 1, 12, 0),
                () -> OffsetTime.of(12, 0, 0, 0, ZoneOffset.ofHours(-5)),
                () -> OffsetDateTime.parse("1960-01-01T12:00-05:00"),
                () -> ZonedDateTime.parse("1960-01-01T12:00-05:00[America/New_York]"),
                () -> Year.of(-100),
                () -> ZoneOffset.ofHours(-5));
        temporals.forEach(temporal -> {
            var one = temporal.get();
            var other = temporal.get();
            assertThat(LEAF_HASHER.hash(one)).as("%s", one).isEqualTo(LEAF_HASHER.hash(other));
        });
    }

    @Test
    void equalNaNsHashEqual() {
        var nan = Double.longBitsToDouble(0x7ff8000000000001L);
        assertThat(Double.valueOf(nan)).isEqualTo(Double.valueOf(Double.NaN));
        assertThat(LEAF_HASHER.hash(nan)).isEqualTo(LEAF_HASHER.hash(Double.NaN));
    }

    private static final LeafHasher<K128> LEAF_HASHER = LeafHasher.create(K128, PojoBytes.TOSTRING);
    private static final TreeHasher<String, K128> TREE_HASHER =
            new RecursiveTreeHasher<>(() -> HashBuilder.forKind(K128), Object::toString, LEAF_HASHER, K128);
    private static final List<String> FIELDS = List.of(
            "id",
            "name",
            "email",
            "created",
            "updated",
            "status",
            "type",
            "owner",
            "tags",
            "version",
            "parent",
            "children",
            "title",
            "description",
            "url",
            "count");

    private static Object hash(Object value) {
        return TREE_HASHER.tree(value).hash();
    }

    private static void assertDifferentHashes(Object one, Object other) {
        assertThat(one).isNotEqualTo(other);
        assertThat(LEAF_HASHER.hash(one)).isNotEqualTo(LEAF_HASHER.hash(other));
    }

    private static Canonicalizer<String, K128> noCollisionsCanonicalizer() {
        return Canonicalizers.canonicalizer(true);
    }

    private static Map<String, Object> map(List<String> keys) {
        var map = new LinkedHashMap<String, Object>();
        keys.forEach(key -> map.put(key, key + "-value"));
        return map;
    }

    private record Left(String value) {
        @Override
        public String toString() {
            return value;
        }
    }

    private record Right(String value) {
        @Override
        public String toString() {
            return value;
        }
    }
}
