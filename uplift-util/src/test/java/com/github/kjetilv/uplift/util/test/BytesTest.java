package com.github.kjetilv.uplift.util.test;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.kjetilv.uplift.util.Bytes;
import java.util.Random;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

/// The long readers and the int and long writers must give the same results as handling one byte at a time,
/// big-endian.
class BytesTest {

    @Test
    void bytesToLongReadsBigEndianAtAnyIndex() {
        var bytes = randomBytes(64);
        IntStream.rangeClosed(0, bytes.length - Long.BYTES)
                .forEach(start -> assertThat(Bytes.bytesToLong(bytes, start))
                        .as("start %d", start)
                        .isEqualTo(byteByByte(bytes, start)));
    }

    @Test
    void toLongsReadsConsecutiveLongs() {
        var bytes = randomBytes(32);
        var longs = Bytes.toLongs(bytes, new long[] {-1L, -1L, -1L, -1L});
        assertThat(longs)
                .containsExactly(
                        byteByByte(bytes, 0), byteByByte(bytes, 8), byteByByte(bytes, 16), byteByByte(bytes, 24));
    }

    @Test
    void longsRoundTrip() {
        var longs = new long[] {0L, -1L, Long.MIN_VALUE, Long.MAX_VALUE, 0x0102030405060708L};
        assertThat(Bytes.toLongs(Bytes.longsToBytes(longs), new long[longs.length]))
                .containsExactly(longs);
    }

    @Test
    void intBytesWritesBigEndian() {
        IntStream.concat(
                        IntStream.of(0, 1, -1, Integer.MIN_VALUE, Integer.MAX_VALUE, 0x01020304),
                        new Random(42).ints(100))
                .forEach(i ->
                        assertThat(Bytes.intBytes(i).bytes()).as("%d", i).containsExactly(bigEndian(i, Integer.BYTES)));
    }

    @Test
    void longBytesWritesBigEndian() {
        LongStream.concat(
                        LongStream.of(0L, 1L, -1L, Long.MIN_VALUE, Long.MAX_VALUE, 0x0102030405060708L),
                        new Random(42).longs(100))
                .forEach(l ->
                        assertThat(Bytes.longBytes(l).bytes()).as("%d", l).containsExactly(bigEndian(l, Long.BYTES)));
    }

    @Test
    void longsToBytesWritesEachLongBigEndian() {
        var longs = new long[] {0x0102030405060708L, -1L, Long.MIN_VALUE};
        var expected = new byte[longs.length * Long.BYTES];
        IntStream.range(0, longs.length)
                .forEach(l ->
                        System.arraycopy(bigEndian(longs[l], Long.BYTES), 0, expected, l * Long.BYTES, Long.BYTES));
        assertThat(Bytes.longsToBytes(longs)).containsExactly(expected);
    }

    private static byte[] bigEndian(long value, int count) {
        var bytes = new byte[count];
        IntStream.range(0, count).forEach(i -> bytes[i] = (byte) (value >>> (8 * (count - 1 - i))));
        return bytes;
    }

    private static byte[] randomBytes(int count) {
        var bytes = new byte[count];
        new Random(42).nextBytes(bytes);
        return bytes;
    }

    private static long byteByByte(byte[] bytes, int start) {
        return IntStream.range(0, Long.BYTES)
                .mapToLong(i -> (bytes[start + i] & 0xFFL) << (8 * (Long.BYTES - 1 - i)))
                .reduce(0L, (a, b) -> a | b);
    }
}
