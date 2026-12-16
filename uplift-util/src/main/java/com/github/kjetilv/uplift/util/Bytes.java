package com.github.kjetilv.uplift.util;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

/// Describes a section of a byte array
@SuppressWarnings("unused")
public record Bytes(byte[] bytes, int offset, int length) {

    public static Bytes from(byte[] bytes) {
        return new Bytes(bytes);
    }

    public static Bytes from(String string) {
        return new Bytes(string.getBytes(UTF_8));
    }

    public static Bytes intBytes(int i) {
        return intToBytes(i, 0, new byte[Integer.BYTES]);
    }

    public static Bytes longBytes(long l) {
        return longToBytes(l, 0, new byte[Long.BYTES]);
    }

    public static Function<Integer, Bytes> intToBytes() {
        return Bytes::intBytes;
    }

    public static Bytes from(BigInteger bigInteger) {
        return from(bigInteger.toByteArray());
    }

    public static Bytes from(BigDecimal bigDecimal) {
        return from(bigDecimal.unscaledValue().toByteArray());
    }

    public static Bytes from(byte b) {
        return from(new byte[] {b});
    }

    public static Bytes from(Byte b) {
        return from(new byte[] {b});
    }

    /// @param bytes Bytes
    /// @param start Index of the first of 8 bytes
    /// @return The 8 bytes as a big-endian long
    public static long bytesToLong(byte[] bytes, int start) {
        return (long) LONGS_BIG_ENDIAN.get(bytes, start);
    }

    public static byte[] longsToBytes(long[] longs) {
        var bytes = new byte[longs.length * Long.BYTES];
        for (var l = 0; l < longs.length; l++) {
            longToBytes(longs[l], l * 8, bytes);
        }
        return bytes;
    }

    /// @param bytes Bytes, at least 8 for each long
    /// @param ls    Target, filled with big-endian longs from the start of the bytes
    /// @return The target
    public static long[] toLongs(byte[] bytes, long[] ls) {
        for (var j = 0; j < ls.length; j++) {
            ls[j] = bytesToLong(bytes, j * Long.BYTES);
        }
        return ls;
    }

    /// Writes the int big-endian at the index
    @SuppressWarnings("SameParameterValue")
    static Bytes intToBytes(int i, int index, byte[] bytes) {
        INTS_BIG_ENDIAN.set(bytes, index, i);
        return new Bytes(bytes);
    }

    static Bytes longBytes(long long0, long long1, long long2, long long3) {
        var bytes = new byte[32];
        longToBytes(long0, 0, bytes);
        longToBytes(long1, 8, bytes);
        longToBytes(long2, 16, bytes);
        longToBytes(long3, 24, bytes);
        return from(bytes);
    }

    static byte[] longBytes(long long0, long long1) {
        var bytes = new byte[16];
        longToBytes(long0, 0, bytes);
        longToBytes(long1, 8, bytes);
        return bytes;
    }

    /// Writes the long big-endian at the index
    static Bytes longToBytes(long l, int index, byte[] bytes) {
        LONGS_BIG_ENDIAN.set(bytes, index, l);
        return from(bytes);
    }

    public Bytes(byte[] bytes) {
        this(bytes, 0, bytes.length);
    }

    public String string() {
        return new String(bytes, offset, length, UTF_8);
    }

    public byte[] copyBytes() {
        return Arrays.copyOfRange(bytes, offset, offset + length);
    }

    /// Reads and writes a long at any index of a byte array, as one access instead of one per byte
    private static final VarHandle LONGS_BIG_ENDIAN =
            MethodHandles.byteArrayViewVarHandle(long[].class, ByteOrder.BIG_ENDIAN);

    /// Writes an int at any index of a byte array, as one access instead of one per byte
    private static final VarHandle INTS_BIG_ENDIAN =
            MethodHandles.byteArrayViewVarHandle(int[].class, ByteOrder.BIG_ENDIAN);
}
