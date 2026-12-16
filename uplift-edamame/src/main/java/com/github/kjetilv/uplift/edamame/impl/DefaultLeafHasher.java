package com.github.kjetilv.uplift.edamame.impl;

import static com.github.kjetilv.uplift.edamame.impl.Tag.BIG_DECIMAL;
import static com.github.kjetilv.uplift.edamame.impl.Tag.BIG_INTEGER;
import static com.github.kjetilv.uplift.edamame.impl.Tag.BOOL;
import static com.github.kjetilv.uplift.edamame.impl.Tag.BYTE;
import static com.github.kjetilv.uplift.edamame.impl.Tag.DAY_OF_WEEK;
import static com.github.kjetilv.uplift.edamame.impl.Tag.DOUBLE;
import static com.github.kjetilv.uplift.edamame.impl.Tag.ERA;
import static com.github.kjetilv.uplift.edamame.impl.Tag.FLOAT;
import static com.github.kjetilv.uplift.edamame.impl.Tag.INSTANT;
import static com.github.kjetilv.uplift.edamame.impl.Tag.INT;
import static com.github.kjetilv.uplift.edamame.impl.Tag.LOCAL_DATE;
import static com.github.kjetilv.uplift.edamame.impl.Tag.LOCAL_DATE_TIME;
import static com.github.kjetilv.uplift.edamame.impl.Tag.LONG;
import static com.github.kjetilv.uplift.edamame.impl.Tag.MONTH;
import static com.github.kjetilv.uplift.edamame.impl.Tag.MONTH_DAY;
import static com.github.kjetilv.uplift.edamame.impl.Tag.NUMBER;
import static com.github.kjetilv.uplift.edamame.impl.Tag.OBJECT;
import static com.github.kjetilv.uplift.edamame.impl.Tag.OFFSET_DATETIME;
import static com.github.kjetilv.uplift.edamame.impl.Tag.OFFSET_TIME;
import static com.github.kjetilv.uplift.edamame.impl.Tag.OTHER_NUMERIC;
import static com.github.kjetilv.uplift.edamame.impl.Tag.OTHER_TEMPORAL;
import static com.github.kjetilv.uplift.edamame.impl.Tag.SHORT;
import static com.github.kjetilv.uplift.edamame.impl.Tag.STRING;
import static com.github.kjetilv.uplift.edamame.impl.Tag.UUID;
import static com.github.kjetilv.uplift.edamame.impl.Tag.YEAR;
import static com.github.kjetilv.uplift.edamame.impl.Tag.YEAR_MONTH;
import static com.github.kjetilv.uplift.edamame.impl.Tag.ZONED_DATETIME;
import static com.github.kjetilv.uplift.edamame.impl.Tag.ZONE_OFFSET;

import module java.base;

import com.github.kjetilv.uplift.edamame.LeafHasher;
import com.github.kjetilv.uplift.edamame.PojoBytes;
import com.github.kjetilv.uplift.hash.Hash;
import com.github.kjetilv.uplift.hash.HashBuilder;
import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.util.Bytes;

/// This default [leaf hasher][LeafHasher] supports typical Java classes, often
/// found in trees.
///
/// @see Tag
public record DefaultLeafHasher<H extends HashKind<H>>(Supplier<HashBuilder<Bytes, H>> newBuilder, PojoBytes pojoBytes)
        implements LeafHasher<H> {
    public DefaultLeafHasher(Supplier<HashBuilder<Bytes, H>> newBuilder, PojoBytes pojoBytes) {
        this.newBuilder = Objects.requireNonNull(newBuilder, "newBuilder");
        this.pojoBytes = Objects.requireNonNull(pojoBytes, "pojoBytes");
    }

    @Override
    public Hash<H> hash(Object leaf) {
        return hashTo(newBuilder.get(), leaf).build();
    }

    private HashBuilder<Bytes, H> hashTo(HashBuilder<Bytes, H> hb, Object leaf) {
        return switch (leaf) {
            case String s -> hashString(STRING.tag(hb), s);
            case Boolean b -> hb.hash(BOOL.bytes()).hash(b ? TRUE_BYTES : FALSE_BYTES);
            case BigDecimal b -> hashBigDecimal(BIG_DECIMAL.tag(hb), b);
            case BigInteger b -> hashBigInteger(BIG_INTEGER.tag(hb), b);
            case UUID u -> hashUuid(UUID.tag(hb), u);
            case Number n -> hashNumber(NUMBER.tag(hb), n);
            case TemporalAccessor temporal -> hashTemporal(hb, temporal);
            default -> hashLeaf(OBJECT.tag(hb), leaf, pojoBytes);
        };
    }

    private static final Bytes TRUE_BYTES = Bytes.from("true");
    private static final Bytes FALSE_BYTES = Bytes.from("false");
    private static final int CACHED_PRIMITIVES = 16 * 1024;
    private static final Bytes[] INT_BYTES = new Bytes[CACHED_PRIMITIVES * 2];
    private static final Bytes[] LONG_BYTES = new Bytes[CACHED_PRIMITIVES * 2];
    private static final Bytes[] BYTE_BYTES = IntStream.rangeClosed(Byte.MIN_VALUE, Byte.MAX_VALUE)
            .mapToObj(i -> Bytes.from((byte) i))
            .toArray(Bytes[]::new);

    private static <K extends HashKind<K>> HashBuilder<Bytes, K> hashNumber(HashBuilder<Bytes, K> hb, Number n) {
        return switch (n) {
            case Long l -> LONG.tag(hb).hash(longBytes(l));
            case Integer i -> INT.tag(hb).hash(intBytes(i));
            // Non-raw bits: all NaN values are equal, as in Double.equals and Float.equals
            case Double d -> DOUBLE.tag(hb).hash(longBytes(Double.doubleToLongBits(d)));
            case Float f -> FLOAT.tag(hb).hash(intBytes(Float.floatToIntBits(f)));
            case Short s -> SHORT.tag(hb).hash(intBytes(s));
            case Byte b -> BYTE.tag(hb).hash(BYTE_BYTES[b - Byte.MIN_VALUE]);
            default -> hashString(hashText(OTHER_NUMERIC.tag(hb), n.getClass().getName()), n.toString());
        };
    }

    private static Bytes intBytes(int i) {
        if (-CACHED_PRIMITIVES < i && i < CACHED_PRIMITIVES) {
            var index = i + CACHED_PRIMITIVES;
            if (INT_BYTES[index] == null) {
                return INT_BYTES[index] = Bytes.intBytes(i);
            }
            return INT_BYTES[index];
        }
        return Bytes.intBytes(i);
    }

    private static Bytes longBytes(long l) {
        if (-CACHED_PRIMITIVES < l && l < CACHED_PRIMITIVES) {
            var index = (int) l + CACHED_PRIMITIVES;
            if (LONG_BYTES[index] == null) {
                return LONG_BYTES[index] = Bytes.longBytes(l);
            }
            return LONG_BYTES[index];
        }
        return Bytes.longBytes(l);
    }

    /// Hashes all fields compared by the type's `equals` method.
    private static <K extends HashKind<K>> HashBuilder<Bytes, K> hashTemporal(
            HashBuilder<Bytes, K> hb, TemporalAccessor t) {
        return switch (t) {
            case Instant i -> hashInstant(INSTANT.tag(hb), i);
            case ChronoLocalDate d ->
                hashLongs(hashText(LOCAL_DATE.tag(hb), d.getChronology().getId()), d.toEpochDay());
            case ChronoLocalDateTime<?> l ->
                hashLongs(
                        hashText(LOCAL_DATE_TIME.tag(hb), l.getChronology().getId()),
                        l.toLocalDate().toEpochDay(),
                        l.toLocalTime().toNanoOfDay());
            case ChronoZonedDateTime<?> z ->
                hashLongs(
                        hashText(
                                hashText(
                                        ZONED_DATETIME.tag(hb),
                                        z.getChronology().getId()),
                                z.getZone().getId()),
                        z.toEpochSecond(),
                        z.toLocalTime().getNano(),
                        z.getOffset().getTotalSeconds());
            case OffsetTime o ->
                hashLongs(
                        OFFSET_TIME.tag(hb),
                        o.toLocalTime().toNanoOfDay(),
                        o.getOffset().getTotalSeconds());
            case OffsetDateTime o ->
                hashLongs(
                        OFFSET_DATETIME.tag(hb),
                        o.toEpochSecond(),
                        o.getNano(),
                        o.getOffset().getTotalSeconds());
            case Year y -> hashLongs(YEAR.tag(hb), y.getValue());
            case YearMonth y -> hashLongs(YEAR_MONTH.tag(hb), y.getYear(), y.getMonthValue());
            case Month m -> hashLongs(MONTH.tag(hb), m.getValue());
            case MonthDay m -> hashLongs(MONTH_DAY.tag(hb), m.getMonthValue(), m.getDayOfMonth());
            case DayOfWeek d -> hashLongs(DAY_OF_WEEK.tag(hb), d.getValue());
            case Era e -> hashLongs(hashText(ERA.tag(hb), e.getClass().getName()), e.getValue());
            case ZoneOffset z -> hashLongs(ZONE_OFFSET.tag(hb), z.getTotalSeconds());
            case TemporalAccessor ta ->
                hashText(hashText(OTHER_TEMPORAL.tag(hb), ta.getClass().getName()), ta.toString());
        };
    }

    private static <K extends HashKind<K>> HashBuilder<Bytes, K> hashLongs(HashBuilder<Bytes, K> hb, long... values) {
        for (var value : values) {
            hb.hash(longBytes(value));
        }
        return hb;
    }

    /// Hashes the length, then the string. The length keeps consecutive strings apart.
    private static <K extends HashKind<K>> HashBuilder<Bytes, K> hashText(HashBuilder<Bytes, K> hb, String string) {
        var bytes = Bytes.from(string);
        return hb.hash(intBytes(bytes.length())).hash(bytes);
    }

    /// Hashes the leaf's class name, then the [PojoBytes] of the leaf. The class name keeps leaves
    /// of different classes apart when their pojo bytes are equal.
    private static <K extends HashKind<K>> HashBuilder<Bytes, K> hashLeaf(
            HashBuilder<Bytes, K> hb, Object leaf, PojoBytes anyHash) {
        return hashText(hb, leaf.getClass().getName()).hash(anyHash.bytes(leaf));
    }

    private static <K extends HashKind<K>> HashBuilder<Bytes, K> hashString(HashBuilder<Bytes, K> hb, String string) {
        return hb.hash(Bytes.from(string));
    }

    private static <K extends HashKind<K>> HashBuilder<Bytes, K> hashInstant(
            HashBuilder<Bytes, K> hb, Instant instant) {
        hb.map(Bytes::longBytes).hash(instant.getEpochSecond()).hash(Long.valueOf(instant.getNano()));
        return hb;
    }

    private static <K extends HashKind<K>> HashBuilder<Bytes, K> hashUuid(HashBuilder<Bytes, K> hb, UUID uuid) {
        hb.map(Bytes::longBytes).hash(uuid.getMostSignificantBits()).hash(uuid.getLeastSignificantBits());
        return hb;
    }

    private static <K extends HashKind<K>> HashBuilder<Bytes, K> hashBigDecimal(
            HashBuilder<Bytes, K> hb, BigDecimal bigDecimal) {
        return hb.hash(Bytes.from(bigDecimal)).hash(intBytes(bigDecimal.scale()));
    }

    private static <K extends HashKind<K>> HashBuilder<Bytes, K> hashBigInteger(
            HashBuilder<Bytes, K> hashBuilder, BigInteger bigInteger) {
        return hashBuilder.hash(Bytes.from(bigInteger));
    }
}
