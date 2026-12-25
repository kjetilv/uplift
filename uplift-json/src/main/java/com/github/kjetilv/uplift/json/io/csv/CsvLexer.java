package com.github.kjetilv.uplift.json.io.csv;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.ReadException;
import com.github.kjetilv.uplift.json.io.source.AbstractByteWindow;
import com.github.kjetilv.uplift.json.io.source.ByteInput;

/// CSV lexer over a window of bytes, see [AbstractByteWindow]. Reads one cell at a time, and tells if the cell
/// ended its row. See [CsvTokens] for the format.
///
/// The cell is the lexeme. It is a view into the window if it lies in the window and has no `""` escapes.
/// Otherwise its bytes are collected in a separate buffer. The cell is valid until the next call.
public final class CsvLexer extends AbstractByteWindow {
    private final byte separator;
    /// The separator in each byte of a word, see [#delimiters(long, long)]
    private final long separators;
    private boolean quoted;

    public CsvLexer(ByteInput input, CsvFormat format) {
        super(input);
        this.separator = separator(format);
        this.separators = separator * ONES;
    }

    public CsvLexer(byte[] bytes, int offset, int length, CsvFormat format) {
        super(bytes, offset, length);
        this.separator = separator(format);
        this.separators = separator * ONES;
    }

    /// Skips line ends
    ///
    /// @return true iff the input has ended
    boolean skipBlankLines() {
        while (available()) {
            var b = buf[pos];
            if (b != '\n' && b != '\r') {
                return false;
            }
            pos++;
        }
        return true;
    }

    /// Reads one cell, and the separator or line end after it. Call [#skipBlankLines()] before the first cell of a
    /// row.
    ///
    /// @return true iff the cell was the last in its row
    boolean readCell() {
        index = 0;
        quoted = available() && buf[pos] == '"';
        if (quoted) {
            pos++;
            quotedCell();
        } else {
            unquotedCell();
        }
        return terminator();
    }

    boolean quoted() {
        return quoted;
    }

    boolean empty() {
        return lexemeLength == 0;
    }

    String string() {
        return new String(lexemeBytes, lexemeOffset, lexemeLength, UTF_8);
    }

    /// @param expected Bytes
    /// @return true iff the cell has these bytes
    boolean is(byte[] expected) {
        return Arrays.equals(lexemeBytes, lexemeOffset, lexemeOffset + lexemeLength, expected, 0, expected.length);
    }

    /// Parses the cell as a number. The number may have a sign, and leading zeros.
    ///
    /// These are parsed directly, without a [String]:
    /// - Integers with at most 18 digits
    /// - Decimals with digits on both sides of the point, at most 18 digits in total, and no exponent
    ///
    /// Others go via [BigDecimal]. Both ways give the same result, also the same scale.
    ///
    /// @return [Long] for integers in range, [BigInteger] for larger integers, [BigDecimal] otherwise, or null
    ///     if the cell is not a number
    java.lang.Number number() {
        var bytes = lexemeBytes;
        var to = lexemeOffset + lexemeLength;
        var negative = bytes[lexemeOffset] == '-';
        var from = negative || bytes[lexemeOffset] == '+' ? lexemeOffset + 1 : lexemeOffset;
        var point = digits(bytes, from, to);
        if (point > from) {
            if (point == to && to - from <= MAX_SAFE_LONG_DIGITS) {
                var value = accumulate(bytes, from, to, 0L);
                return negative ? -value : value;
            }
            if (point < to && bytes[point] == '.') {
                var end = digits(bytes, point + 1, to);
                var scale = end - point - 1;
                if (end == to && scale > 0 && to - from - 1 <= MAX_SAFE_LONG_DIGITS) {
                    var unscaled = accumulate(bytes, point + 1, to, accumulate(bytes, from, point, 0L));
                    return BigDecimal.valueOf(negative ? -unscaled : unscaled, scale);
                }
            }
        }
        try {
            var number = new BigDecimal(string());
            return number.scale() > 0 ? number : integer(number);
        } catch (NumberFormatException _) {
            return null;
        }
    }

    /// Checks the cell against the JSON number grammar: an optional `-`, then `0` or digits that do not start
    /// with `0`, then optionally a point with digits, then optionally an exponent. So `007`, `+5`, `1.` and `.5`
    /// are not JSON numbers.
    ///
    /// @return true iff the cell is a JSON number
    boolean jsonNumber() {
        var bytes = lexemeBytes;
        var to = lexemeOffset + lexemeLength;
        var i = lexemeOffset < to && bytes[lexemeOffset] == '-' ? lexemeOffset + 1 : lexemeOffset;
        if (i == to) {
            return false;
        }
        if (bytes[i] == '0') {
            i++;
        } else {
            var end = digits(bytes, i, to);
            if (end == i) {
                return false;
            }
            i = end;
        }
        if (i < to && bytes[i] == '.') {
            var end = digits(bytes, i + 1, to);
            if (end == i + 1) {
                return false;
            }
            i = end;
        }
        if (i < to && (bytes[i] == 'e' || bytes[i] == 'E')) {
            i++;
            if (i < to && (bytes[i] == '+' || bytes[i] == '-')) {
                i++;
            }
            var end = digits(bytes, i, to);
            if (end == i) {
                return false;
            }
            i = end;
        }
        return i == to;
    }

    /// Reads an unquoted cell, up to the next separator, line end or end of input
    private void unquotedCell() {
        var start = pos;
        while (true) {
            var i = delimiter(pos);
            pos = i;
            if (i < limit || !streaming) {
                if (index == 0) {
                    lexeme(buf, start, i - start);
                } else {
                    collect(start, i);
                }
                return;
            }
            append(start, i);
            if (!fill()) {
                lexeme(collected, 0, index);
                return;
            }
            start = pos;
        }
    }

    /// Finds the first separator or line end in the window.
    ///
    /// Eight bytes are tested at a time, as a little-endian long. Reads stay below [#limit], since a source
    /// may scan part of a caller's array.
    ///
    /// @param from Index to start at
    /// @return Index of the first separator or line end, or [#limit] if there is none
    private int delimiter(int from) {
        var i = from;
        var buf = this.buf;
        var limit = this.limit;
        var separator = this.separator;
        var separators = this.separators;
        while (i <= limit - Long.BYTES) {
            var marks = delimiters((long) LONGS.get(buf, i), separators);
            if (marks != 0) {
                return i + (Long.numberOfTrailingZeros(marks) >>> 3);
            }
            i += Long.BYTES;
        }
        while (i < limit && !delimiter(buf[i], separator)) {
            i++;
        }
        return i;
    }

    /// Reads a quoted cell after the opening quote, up to and including the closing quote. `""` is decoded to
    /// `"`.
    private void quotedCell() {
        var opening = position() - 1;
        var start = pos;
        while (true) {
            var i = pos;
            while (i < limit && buf[i] != '"') {
                i++;
            }
            if (i == limit) {
                append(start, i);
                pos = i;
                if (!fill()) {
                    throw new ReadException("Unterminated quoted cell", null, opening);
                }
                start = pos;
                continue;
            }
            if (i + 1 < limit && buf[i + 1] == '"') {
                append(start, i + 1);
                pos = i + 2;
                start = pos;
                continue;
            }
            if (i + 1 < limit || !streaming) {
                pos = i + 1;
                if (index == 0) {
                    lexeme(buf, start, i - start);
                } else {
                    collect(start, i);
                }
                return;
            }
            // The quote is the last byte in the window. The next byte tells if it is escaped.
            append(start, i);
            pos = i + 1;
            if (available() && buf[pos] == '"') {
                add((byte) '"');
                pos++;
                start = pos;
                continue;
            }
            lexeme(collected, 0, index);
            return;
        }
    }

    /// Reads the separator or line end after a cell
    ///
    /// @return true iff the row ended
    private boolean terminator() {
        if (!available()) {
            return true;
        }
        var b = buf[pos];
        if (b == separator) {
            pos++;
            return false;
        }
        return switch (b) {
            case '\n' -> {
                pos++;
                yield true;
            }
            // The `\n` of `\r\n` is not read here. Reading it could refill the window, and so overwrite the cell.
            // [#skipBlankLines()] reads it at the start of the next row.
            case '\r' -> {
                pos++;
                yield true;
            }
            default -> throw new ReadException("Unexpected character after quoted cell", null, position());
        };
    }

    /// Any integer with this many digits or fewer fits in a long
    private static final int MAX_SAFE_LONG_DIGITS = 18;
    private static final BigDecimal LONG_MIN = BigDecimal.valueOf(Long.MIN_VALUE);
    private static final BigDecimal LONG_MAX = BigDecimal.valueOf(Long.MAX_VALUE);
    private static final VarHandle LONGS = MethodHandles.byteArrayViewVarHandle(long[].class, ByteOrder.LITTLE_ENDIAN);
    private static final long ONES = 0x0101010101010101L;
    private static final long HIGH_BITS = 0x8080808080808080L;
    private static final long LINE_FEEDS = '\n' * ONES;
    private static final long CARRIAGE_RETURNS = '\r' * ONES;

    /// Marks the bytes of a word that are a separator, `\n` or `\r`, by setting their high bits. Each test is the
    /// classic "has zero byte" bit trick, on the word XOR the byte repeated. A test can also mark a byte after a
    /// true match, through a borrow, but never before the first true match. The lowest mark is therefore always
    /// the first delimiter. Bytes with the high bit set, as in multibyte UTF-8, are never marked.
    ///
    /// @param word       Eight bytes, the first in the lowest bits
    /// @param separators The separator in each byte. ASCII, so its high bit is not set
    /// @return Marks, or 0 if no byte is a delimiter
    private static long delimiters(long word, long separators) {
        var cellEnds = word ^ separators;
        var lineFeeds = word ^ LINE_FEEDS;
        var carriageReturns = word ^ CARRIAGE_RETURNS;
        return (cellEnds - ONES & ~cellEnds | lineFeeds - ONES & ~lineFeeds | carriageReturns - ONES & ~carriageReturns)
                & HIGH_BITS;
    }

    /// @param format Format, or null for [CsvFormat#DEFAULT]
    private static byte separator(CsvFormat format) {
        return (byte) (format == null ? CsvFormat.DEFAULT : format).separator();
    }

    private static boolean delimiter(byte b, byte separator) {
        return b == separator || b == '\n' || b == '\r';
    }

    /// @return Index of the first non-digit at or after `from`, or `to` if there is none
    private static int digits(byte[] bytes, int from, int to) {
        var i = from;
        while (i < to && bytes[i] >= '0' && bytes[i] <= '9') {
            i++;
        }
        return i;
    }

    /// @param initial Value of the digits before `from`
    /// @return Value of the digits, appended to `initial`
    private static long accumulate(byte[] bytes, int from, int to, long initial) {
        var value = initial;
        for (var i = from; i < to; i++) {
            value = value * 10 + bytes[i] - '0';
        }
        return value;
    }

    /// @param number Number with scale 0 or less
    /// @return [Long] if in range, otherwise [BigInteger]
    private static java.lang.Number integer(BigDecimal number) {
        return number.compareTo(LONG_MIN) >= 0 && number.compareTo(LONG_MAX) <= 0
                ? number.longValueExact()
                : number.toBigIntegerExact();
    }
}
