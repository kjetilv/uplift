package com.github.kjetilv.uplift.json.bytes;

import module java.base;

import com.github.kjetilv.uplift.json.Token;
import com.github.kjetilv.uplift.json.TokenResolver;
import com.github.kjetilv.uplift.json.io.ReadException;
import com.github.kjetilv.uplift.json.rw.BytesSource;
import com.github.kjetilv.uplift.util.Bytes;

/// JSON lexer over a window of bytes, see [AbstractByteWindow].
///
/// Sources that hold all input in a byte array pass it to [#AbstractIntsBytesSource(byte\[\], int, int)], and
/// are scanned in place. Streaming sources pass a [ByteInput] to [#AbstractIntsBytesSource(ByteInput)].
///
/// Lexemes are returned as views into the window where possible: a string without escapes, or a number,
/// that lies within the window. Otherwise they are collected in a separate buffer. A lexeme is valid until the
/// next call to this source.
///
/// The current lexeme is held as an array range, not as a [Bytes] instance, so that the methods that
/// return a string, a field or a number do not allocate one. [#lexeme()] creates it on demand.
public abstract class AbstractIntsBytesSource extends AbstractByteWindow implements BytesSource {

    /// Streaming source
    ///
    /// @param input Input
    protected AbstractIntsBytesSource(ByteInput input) {
        super(input);
    }

    /// Source with all input in an array, scanned in place
    ///
    /// @param bytes  Input
    /// @param offset Start of input
    /// @param length Length of input
    protected AbstractIntsBytesSource(byte[] bytes, int offset, int length) {
        super(bytes, offset, length);
    }

    @Override
    public Token.Field spoolField(TokenResolver resolver) {
        spoolQuoted();
        return resolver.get(lexemeBytes, lexemeOffset, lexemeLength);
    }

    @Override
    public <T> T spoolNumber(LexemeParser<T> parser) {
        scanNumber();
        return parser.parse(lexemeBytes, lexemeOffset, lexemeLength);
    }

    @Override
    public String spoolStringValue() {
        spoolQuoted();
        return new String(lexemeBytes, lexemeOffset, lexemeLength, StandardCharsets.UTF_8);
    }

    @Override
    public int chomp() {
        lexemeLength = 0;
        while (true) {
            var c = peek();
            switch (c) {
                case 0 -> {
                    return 0;
                }
                case ' ', '\n', '\t', '\r', '\f' -> pos++;
                default -> {
                    pos++;
                    return c;
                }
            }
        }
    }

    @Override
    public boolean done() {
        while (true) {
            switch (peek()) {
                case ' ', '\n', '\t', '\r', '\f' -> pos++;
                case 0 -> {
                    return true;
                }
                default -> {
                    return false;
                }
            }
        }
    }

    @Override
    public Bytes lexeme() {
        return lexemeLength == 0 ? EMPTY : new Bytes(lexemeBytes, lexemeOffset, lexemeLength);
    }

    @Override
    public void skip(char c1, char c2, char c3) {
        expect(c1, c2, c3);
    }

    @Override
    public void skip(char c1, char c2, char c3, char c4) {
        expect(c1, c2, c3, c4);
    }

    @Override
    public Bytes spoolField() {
        spoolQuoted();
        return lexeme();
    }

    /// Collects the characters of a number, starting with the character returned by the last [#chomp()].
    /// The grammar is checked by the caller.
    @Override
    public Bytes spoolNumber() {
        scanNumber();
        return lexeme();
    }

    @Override
    public Bytes spoolString() {
        spoolQuoted();
        return lexeme();
    }

    /// Scans the characters of a number into the lexeme, starting with the character returned by the last
    /// [#chomp()]
    private void scanNumber() {
        index = 0;
        var start = pos - 1;
        var prev = buf[start];
        while (true) {
            var i = pos;
            while (i < limit && isNumberPart(buf[i], prev)) {
                prev = buf[i];
                i++;
            }
            pos = i;
            if (i < limit || !streaming) {
                if (index == 0) {
                    lexeme(buf, start, i - start);
                } else {
                    collect(start, i);
                }
                return;
            }
            collect(start, i);
            if (!fill()) {
                return;
            }
            start = pos;
        }
    }

    /// Reads a string after the opening quote, up to and including the closing quote. Escapes are decoded:
    /// the lexeme holds the UTF-8 bytes of the decoded string.
    private void spoolQuoted() {
        index = 0;
        var start = pos;
        while (true) {
            var i = plain(pos);
            if (i == limit) {
                append(start, i);
                pos = i;
                if (!fill()) {
                    fail("Unterminated string");
                }
                start = pos;
                continue;
            }
            var b = buf[i];
            if (b == '"') {
                pos = i + 1;
                if (index == 0) {
                    lexeme(buf, start, i - start);
                } else {
                    collect(start, i);
                }
                return;
            }
            append(start, i);
            if (b == '\\') {
                pos = i + 1;
                unescape();
                start = pos;
            } else {
                pos = i;
                fail("Unescaped control character " + b);
            }
        }
    }

    /// Finds the end of plain string content: the first quote, backslash or control character.
    ///
    /// Eight bytes are tested at a time, as a little-endian long. Reads stay below [#limit], since a source
    /// may scan part of a caller's array.
    ///
    /// @param from Index to start at
    /// @return Index of the first special byte, or [#limit] if there is none
    private int plain(int from) {
        var i = from;
        var buf = this.buf;
        var limit = this.limit;
        while (i <= limit - Long.BYTES) {
            var special = special((long) LONGS.get(buf, i));
            if (special != 0) {
                return i + (Long.numberOfTrailingZeros(special) >>> 3);
            }
            i += Long.BYTES;
        }
        while (i < limit && !special(buf[i])) {
            i++;
        }
        return i;
    }

    /// Decodes the escape sequence after a backslash. A malformed unicode escape is an error.
    private void unescape() {
        var c = next();
        switch (c) {
            case 'b' -> add((byte) '\b');
            case 'f' -> add((byte) '\f');
            case 'n' -> add((byte) '\n');
            case 'r' -> add((byte) '\r');
            case 't' -> add((byte) '\t');
            case 'u' -> unicodeEscape();
            case 0 -> fail("Unterminated string");
            // Lenient, as before: an unknown escaped character, also a raw control character, is kept as it is
            default -> add(c);
        }
    }

    /// Decodes the hex digits of a unicode escape, and a following low surrogate escape if the first is a high
    /// surrogate. A lone surrogate becomes U+FFFD.
    @SuppressWarnings("NumericCastThatLosesPrecision")
    private void unicodeEscape() {
        var unit = (char) hex4();
        if (!Character.isHighSurrogate(unit)) {
            addUtf8(Character.isSurrogate(unit) ? REPLACEMENT : unit);
            return;
        }
        if (peek() != '\\') {
            addUtf8(REPLACEMENT);
            return;
        }
        pos++;
        if (peek() != 'u') {
            addUtf8(REPLACEMENT);
            unescape();
            return;
        }
        pos++;
        var low = (char) hex4();
        if (Character.isLowSurrogate(low)) {
            addUtf8(Character.toCodePoint(unit, low));
        } else {
            addUtf8(REPLACEMENT);
            addUtf8(Character.isSurrogate(low) ? REPLACEMENT : low);
        }
    }

    private int hex4() {
        var value = 0;
        for (var i = 0; i < 4; i++) {
            var digit = Character.digit(next(), 16);
            if (digit < 0) {
                fail("Invalid unicode escape");
            }
            value = value << 4 | digit;
        }
        return value;
    }

    private void expect(char... chars) {
        for (var c : chars) {
            var b = next();
            if (b != c) {
                throw new ReadException("Expected `" + new String(chars) + "`", "<" + (char) b + ">", position());
            }
        }
    }

    @SuppressWarnings("NumericCastThatLosesPrecision")
    private void addUtf8(int codePoint) {
        if (codePoint < 0x80) {
            add((byte) codePoint);
        } else if (codePoint < 0x800) {
            add((byte) (0xC0 | codePoint >> 6));
            add((byte) (0x80 | codePoint & 0x3F));
        } else if (codePoint < 0x10000) {
            add((byte) (0xE0 | codePoint >> 12));
            add((byte) (0x80 | codePoint >> 6 & 0x3F));
            add((byte) (0x80 | codePoint & 0x3F));
        } else {
            add((byte) (0xF0 | codePoint >> 18));
            add((byte) (0x80 | codePoint >> 12 & 0x3F));
            add((byte) (0x80 | codePoint >> 6 & 0x3F));
            add((byte) (0x80 | codePoint & 0x3F));
        }
    }

    private static final Bytes EMPTY = new Bytes(NO_BYTES, 0, 0);

    private static final int REPLACEMENT = 0xFFFD;

    private static final VarHandle LONGS = MethodHandles.byteArrayViewVarHandle(long[].class, ByteOrder.LITTLE_ENDIAN);

    private static final long ONES = 0x0101010101010101L;

    private static final long HIGH_BITS = 0x8080808080808080L;

    private static final long QUOTES = '"' * ONES;

    private static final long BACKSLASHES = '\\' * ONES;

    private static final long SPACES = ' ' * ONES;

    /// Marks the bytes of a word that are a quote, a backslash or a control character, by setting their high
    /// bits. Each test is the classic "has zero byte" or "has byte less than" bit trick. A test can also mark a
    /// byte after a true match, through a borrow, but never before the first true match. The lowest mark is
    /// therefore always the first special byte.
    ///
    /// @param word Eight bytes, the first in the lowest bits
    /// @return Marks, or 0 if no byte is special
    private static long special(long word) {
        var quotes = word ^ QUOTES;
        var backslashes = word ^ BACKSLASHES;
        return (quotes - ONES & ~quotes | backslashes - ONES & ~backslashes | word - SPACES & ~word) & HIGH_BITS;
    }

    private static boolean special(byte b) {
        return b == '"' || b == '\\' || b >= 0 && b < 0x20;
    }

    /// Number characters: digits, `.`, `e`, `E`, and `+` or `-` right after `e` or `E`. A `-` elsewhere ends the
    /// number, so that `5-5` is read as two numbers.
    private static boolean isNumberPart(byte b, byte prev) {
        return b >= '0' && b <= '9'
                || b == '.'
                || b == 'e'
                || b == 'E'
                || (b == '-' || b == '+') && (prev == 'e' || prev == 'E');
    }
}
