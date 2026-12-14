package com.github.kjetilv.uplift.json.bytes;

import module java.base;

/// Input from a string, encoded as UTF-8 one read at a time. The whole string is never copied.
///
/// The bytes are the same as from [String#getBytes(java.nio.charset.Charset)] with UTF-8: a surrogate without
/// its pair becomes `?`. When a character does not fit in the space that is left, its bytes are kept and written
/// first in the next read. So every read with a length of 1 or more writes at least one byte.
///
/// Each read copies the next characters with [String#getChars(int, int, char\[\], int)] into a reused array,
/// and encodes them with the JDK UTF-8 encoder, which has a fast path for arrays. A character that the encoder
/// cannot take, because it does not fit or is a high surrogate at the end of the array, is encoded by
/// [#encode(int)]. In `CsvReadBenchmark`, a loop with [String#charAt(int)] for each character was 2 times slower.
final class StringInput implements ByteInput {

    private final String string;

    private final int length;

    private int next;

    /// Bytes of a character that did not fit in the previous read
    private final byte[] pending = new byte[4];

    private int pendingFrom;

    private int pendingTo;

    /// Characters copied from the string for the current read
    private final char[] chars;

    /// Replaces a surrogate without its pair with `?`, as [String#getBytes(java.nio.charset.Charset)] does
    private final CharsetEncoder encoder = StandardCharsets.UTF_8
            .newEncoder()
            .onMalformedInput(CodingErrorAction.REPLACE)
            .onUnmappableCharacter(CodingErrorAction.REPLACE);

    StringInput(String string) {
        this.string = Objects.requireNonNull(string, "string");
        this.length = string.length();
        this.chars = new char[Math.min(length, CHUNK)];
    }

    @Override
    public int read(byte[] dst, int offset, int length) {
        if (next == this.length && pendingFrom == pendingTo) {
            return -1;
        }
        var pos = offset;
        var end = offset + length;
        while (pendingFrom < pendingTo && pos < end) {
            dst[pos++] = pending[pendingFrom++];
        }
        while (pos < end && next < this.length) {
            // A character gives at least one byte, so this many characters never give too few bytes
            var count = Math.min(Math.min(end - pos, chars.length), this.length - next);
            string.getChars(next, next + count, chars, 0);
            var in = CharBuffer.wrap(chars, 0, count);
            var out = ByteBuffer.wrap(dst, pos, end - pos);
            encoder.encode(in, out, false);
            pos = out.position();
            if (in.position() > 0) {
                next += in.position();
                continue;
            }
            // The next character does not fit, or is a high surrogate at the end of the chunk
            var width = encode(next);
            next += width > 3 ? 2 : 1;
            var fits = Math.min(pendingTo, end - pos);
            System.arraycopy(pending, 0, dst, pos, fits);
            pos += fits;
            pendingFrom = fits;
        }
        return pos - offset;
    }

    private static final int CHUNK = 8192;

    /// Encodes the character at `i` into [#pending]
    ///
    /// @return Number of bytes
    private int encode(int i) {
        var c = string.charAt(i);
        if (c < 0x800) {
            pending[0] = (byte) (0xC0 | c >> 6);
            pending[1] = (byte) (0x80 | c & 0x3F);
            return pendingTo = 2;
        }
        if (Character.isSurrogate(c)) {
            if (Character.isHighSurrogate(c) && i + 1 < length && Character.isLowSurrogate(string.charAt(i + 1))) {
                var cp = Character.toCodePoint(c, string.charAt(i + 1));
                pending[0] = (byte) (0xF0 | cp >> 18);
                pending[1] = (byte) (0x80 | cp >> 12 & 0x3F);
                pending[2] = (byte) (0x80 | cp >> 6 & 0x3F);
                pending[3] = (byte) (0x80 | cp & 0x3F);
                return pendingTo = 4;
            }
            pending[0] = '?';
            return pendingTo = 1;
        }
        pending[0] = (byte) (0xE0 | c >> 12);
        pending[1] = (byte) (0x80 | c >> 6 & 0x3F);
        pending[2] = (byte) (0x80 | c & 0x3F);
        return pendingTo = 3;
    }
}
