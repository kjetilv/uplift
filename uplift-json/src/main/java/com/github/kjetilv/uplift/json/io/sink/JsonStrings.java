package com.github.kjetilv.uplift.json.io.sink;

import module java.base;

/// Escaping of string content for JSON output.
public final class JsonStrings {
    /// Escapes `"`, `\` and all control characters below U+0020. The common control characters use their
    /// short forms (`\n`, `\t` and so on), the others a six-character unicode escape. Other characters are
    /// written as they are.
    ///
    /// @param value String content, without quotes
    /// @return Escaped content, the same instance if nothing needs escaping
    public static String escape(String value) {
        var first = firstEscape(value);
        if (first == value.length()) {
            return value;
        }
        return escape(value, first, new StringBuilder(value.length() + 16).append(value, 0, first))
                .toString();
    }

    /// Appends escaped content, as [#escape(String)] would return it.
    ///
    /// @param value String content, without quotes
    /// @param target Target
    /// @return The target
    public static StringBuilder escape(String value, StringBuilder target) {
        var first = firstEscape(value);
        target.append(value, 0, first);
        return first == value.length() ? target : escape(value, first, target);
    }

    /// @param c A character
    /// @return The character as a string, shared for ASCII
    public static String string(char c) {
        return c < ASCII.length ? ASCII[c] : String.valueOf(c);
    }

    /// Whether a value counts as JSON null: null, an empty optional, or a map with no entries other than
    /// ones that count as null. Map entries with such values are left out, and such maps are written as
    /// `null`. In lists, they are written as `null`, to keep the indexes of the other elements.
    ///
    /// @param value Value
    /// @return True if the value counts as null
    public static boolean writesNull(Object value) {
        return switch (value) {
            case null -> true;
            case Optional<?> optional -> optional.isEmpty() || writesNull(optional.get());
            case Map<?, ?> map -> noValues(map);
            default -> false;
        };
    }

    static boolean needsEscape(char c) {
        return c < 0x20 || c == '"' || c == '\\';
    }

    /// Finds the first byte that [needs escape][#needsEscape(char)], in UTF-8 bytes. All such bytes are
    /// ASCII, and the bytes of a multibyte UTF-8 sequence are all 0x80 or above, so a byte test is enough.
    ///
    /// Eight bytes are tested at a time, as a little-endian long.
    ///
    /// @param bytes UTF-8 bytes
    /// @param from  Index to start at
    /// @param to    End index, exclusive
    /// @return Index of the first byte that needs escape, or `to` if there is none
    static int firstEscape(byte[] bytes, int from, int to) {
        var i = from;
        while (i <= to - Long.BYTES) {
            var special = special((long) LONGS.get(bytes, i));
            if (special != 0) {
                return i + (Long.numberOfTrailingZeros(special) >>> 3);
            }
            i += Long.BYTES;
        }
        while (i < to && !needsEscape(bytes[i])) {
            i++;
        }
        return i;
    }

    /// @param c A character that [needs escape][#needsEscape(char)]
    /// @return Its short escape, or null if it needs a unicode escape
    static String shortEscape(char c) {
        return switch (c) {
            case '"' -> "\\\"";
            case '\\' -> "\\\\";
            case '\b' -> "\\b";
            case '\f' -> "\\f";
            case '\n' -> "\\n";
            case '\r' -> "\\r";
            case '\t' -> "\\t";
            default -> null;
        };
    }

    static char hex(int nibble) {
        return HEX[nibble];
    }

    private JsonStrings() {}

    private static final char[] HEX = "0123456789abcdef".toCharArray();
    private static final String[] ASCII =
            IntStream.range(0, 128).mapToObj(c -> String.valueOf((char) c)).toArray(String[]::new);
    private static final VarHandle LONGS = MethodHandles.byteArrayViewVarHandle(long[].class, ByteOrder.LITTLE_ENDIAN);
    private static final long ONES = 0x0101010101010101L;
    private static final long HIGH_BITS = 0x8080808080808080L;
    private static final long QUOTES = '"' * ONES;
    private static final long BACKSLASHES = '\\' * ONES;
    private static final long SPACES = ' ' * ONES;

    private static boolean needsEscape(byte b) {
        return b >= 0 && needsEscape((char) b);
    }

    /// Marks the bytes of a word that are a quote, a backslash or a control character, by setting their high
    /// bits. Each test is the classic "has zero byte" or "has byte less than" bit trick. A test can also mark a
    /// byte after a true match, through a borrow, but never before the first true match. The lowest mark is
    /// therefore always the first byte that needs escape. Bytes of 0x80 and above are never marked.
    ///
    /// @param word Eight bytes, the first in the lowest bits
    /// @return Marks, or 0 if no byte needs escape
    private static long special(long word) {
        var quotes = word ^ QUOTES;
        var backslashes = word ^ BACKSLASHES;
        return (quotes - ONES & ~quotes | backslashes - ONES & ~backslashes | word - SPACES & ~word) & HIGH_BITS;
    }

    private static int firstEscape(String value) {
        var length = value.length();
        var first = 0;
        while (first < length && !needsEscape(value.charAt(first))) {
            first++;
        }
        return first;
    }

    private static StringBuilder escape(String value, int first, StringBuilder escaped) {
        var length = value.length();
        var start = first;
        for (var i = first; i < length; i++) {
            var c = value.charAt(i);
            if (needsEscape(c)) {
                escaped.append(value, start, i);
                var shortEscape = shortEscape(c);
                if (shortEscape == null) {
                    escaped.append("\\u00").append(HEX[c >> 4]).append(HEX[c & 0xF]);
                } else {
                    escaped.append(shortEscape);
                }
                start = i + 1;
            }
        }
        return escaped.append(value, start, length);
    }

    private static boolean noValues(Map<?, ?> map) {
        for (var value : map.values()) {
            if (!writesNull(value)) {
                return false;
            }
        }
        return true;
    }
}
