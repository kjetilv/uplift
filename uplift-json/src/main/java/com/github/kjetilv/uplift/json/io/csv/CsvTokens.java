package com.github.kjetilv.uplift.json.io.csv;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.io.Token;
import com.github.kjetilv.uplift.json.io.TokenResolver;
import com.github.kjetilv.uplift.json.io.pull.Tokens;
import com.github.kjetilv.uplift.json.io.source.ByteInput;

/// [Tokens] for CSV with a header row. Each data row gives one object: [Token#BEGIN_OBJECT], then for each
/// column the field, [Token#COLON] and the value, separated by [Token#COMMA], and then [Token#END_OBJECT].
///
/// The header row names the fields. The [Callbacks] resolve the names and give the value type of each field,
/// see [Callbacks#valueType(Token.Field)]. A column with no known field is skipped.
///
/// Callbacks without a [TokenResolver] get plain values, as [com.github.kjetilv.uplift.json.Json] does: every
/// column is a field with the header name, a repeated name is an error, and each value gets its type from its
/// text. A quoted cell is a string, an empty cell is [Token#NULL], `true` and `false` are booleans, a JSON number
/// is a number, and other cells are strings. `007`, `+5`, `1.` and `.5` are not JSON numbers.
///
/// A column can also name a field of a nested value, see [Callbacks#nested(Token.Field)]. The fields of a nested
/// value are then sent as a nested object, in the place of the first of its columns. If all its cells in a row
/// are empty, the nested value is [Token#NULL]. A name is looked up in the outer value first, then in the nested
/// values.
///
/// Cells follow RFC 4180:
/// - Cells are separated by commas, or by the separator of the [CsvFormat]. Rows end with `\n`, `\r\n` or the end of
/// the input
/// - A quoted cell may contain separators, line breaks, and quotes written as `""`
/// - An empty cell is [Token#NULL]. For a string field, a quoted empty cell is an empty string
/// - Each row must have as many cells as the header
///
/// Blank lines are ignored. A UTF-8 byte order mark at the start is ignored.
///
/// For typed columns, numbers may have a sign, and leading zeros. Booleans are `true` or `false`.
///
/// A document where no column is in a nested value gets [Tokens] that send each cell as it is read. Otherwise,
/// each row is read before its tokens are sent. The choice is made once, from the header.
public final class CsvTokens {
    /// @param bytes     CSV document
    /// @param callbacks Callbacks, to resolve the header
    /// @return Tokens
    public static Tokens of(byte[] bytes, Callbacks callbacks) {
        return of(bytes, callbacks, null);
    }

    /// @param bytes     CSV document
    /// @param callbacks Callbacks, to resolve the header
    /// @param format    Format, or null for [CsvFormat#DEFAULT]
    /// @return Tokens
    public static Tokens of(byte[] bytes, Callbacks callbacks, CsvFormat format) {
        return of(new CsvLexer(bytes, 0, bytes.length, format), callbacks);
    }

    /// @param bytes     Bytes with a CSV document
    /// @param offset    Start of the document
    /// @param length    Length of the document
    /// @param callbacks Callbacks, to resolve the header
    /// @return Tokens
    public static Tokens of(byte[] bytes, int offset, int length, Callbacks callbacks) {
        return of(new CsvLexer(bytes, offset, length, null), callbacks);
    }

    /// @param input     Streaming input
    /// @param callbacks Callbacks, to resolve the header
    /// @return Tokens
    public static Tokens of(ByteInput input, Callbacks callbacks) {
        return of(input, callbacks, null);
    }

    /// @param input     Streaming input
    /// @param callbacks Callbacks, to resolve the header
    /// @param format    Format, or null for [CsvFormat#DEFAULT]
    /// @return Tokens
    public static Tokens of(ByteInput input, Callbacks callbacks, CsvFormat format) {
        return of(new CsvLexer(input, format), callbacks);
    }

    private CsvTokens() {}

    /// Tokens for plain values, with no header row. Each row is an array, and each value gets its type from its
    /// text, as with callbacks without a [TokenResolver]. Rows can have different numbers of cells.
    ///
    /// @param input  CSV
    /// @param format Format, or null for [CsvFormat#DEFAULT]
    /// @return Tokens
    public static Tokens arrays(ByteInput input, CsvFormat format) {
        return new ArrayCsvTokens(new CsvLexer(input, format));
    }

    /// @see #arrays(ByteInput, CsvFormat)
    public static Tokens arrays(byte[] bytes, CsvFormat format) {
        return new ArrayCsvTokens(new CsvLexer(bytes, 0, bytes.length, format));
    }

    private static Tokens of(CsvLexer lexer, Callbacks callbacks) {
        var header = callbacks
                .tokenResolver()
                .map(resolver -> CsvHeader.read(lexer, callbacks, resolver))
                .orElseGet(() -> CsvHeader.readPlain(lexer));
        return header.flat() ? new FlatCsvTokens(header) : new NestedCsvTokens(header);
    }
}
