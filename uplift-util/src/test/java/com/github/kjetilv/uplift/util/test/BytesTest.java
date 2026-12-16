package com.github.kjetilv.uplift.util.test;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.kjetilv.uplift.util.Bytes;
import java.util.Random;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/// The long readers must give the same values as reading one byte at a time, big-endian.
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
