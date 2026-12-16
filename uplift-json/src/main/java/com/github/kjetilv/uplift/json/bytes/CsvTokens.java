package com.github.kjetilv.uplift.json.bytes;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.Token;
import com.github.kjetilv.uplift.json.TokenResolver;
import com.github.kjetilv.uplift.json.Tokens;

/// [Tokens] for CSV with a header row. Each data row gives one object: [Token#BEGIN_OBJECT], then for each
/// column the field, [Token#COLON] and the value, separated by [Token#COMMA], and then [Token#END_OBJECT].
///
/// The header row names the fields. The [Callbacks] resolve the names and give the value type of each field,
/// see [Callbacks#valueType(Token.Field)]. A column with no known field is skipped. Callbacks without a
/// [TokenResolver] get all columns, as strings.
///
/// A column can also name a field of a nested value, see [Callbacks#nested(Token.Field)]. The fields of a nested
/// value are then sent as a nested object, in the place of the first of its columns. If all its cells in a row
/// are empty, the nested value is [Token#NULL]. A name is looked up in the outer value first, then in the nested
/// values.
///
/// Cells follow RFC 4180:
/// - Cells are separated by commas. Rows end with `\n`, `\r\n` or the end of the input
/// - A quoted cell may contain commas, line breaks, and quotes written as `""`
/// - An empty cell is [Token#NULL]. For a string field, a quoted empty cell is an empty string
/// - Each row must have as many cells as the header
///
/// Blank lines are ignored. A UTF-8 byte order mark at the start is ignored.
///
/// Numbers may have a sign, and leading zeros. Booleans are `true` or `false`.
///
/// A document where no column is in a nested value gets [Tokens] that send each cell as it is read. Otherwise,
/// each row is read before its tokens are sent. The choice is made once, from the header.
public final class CsvTokens {
    /// @param bytes     CSV document
    /// @param callbacks Callbacks, to resolve the header
    /// @return Tokens
    public static Tokens of(byte[] bytes, Callbacks callbacks) {
        return of(bytes, 0, bytes.length, callbacks);
    }

    /// @param bytes     Bytes with a CSV document
    /// @param offset    Start of the document
    /// @param length    Length of the document
    /// @param callbacks Callbacks, to resolve the header
    /// @return Tokens
    public static Tokens of(byte[] bytes, int offset, int length, Callbacks callbacks) {
        return of(new CsvLexer(bytes, offset, length), callbacks);
    }

    /// @param input     Streaming input
    /// @param callbacks Callbacks, to resolve the header
    /// @return Tokens
    public static Tokens of(ByteInput input, Callbacks callbacks) {
        return of(new CsvLexer(input), callbacks);
    }

    private CsvTokens() {}

    private static Tokens of(CsvLexer lexer, Callbacks callbacks) {
        var header = CsvHeader.read(lexer, callbacks);
        return header.flat() ? new FlatCsvTokens(header) : new NestedCsvTokens(header);
    }
}
