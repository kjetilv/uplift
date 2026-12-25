package com.github.kjetilv.uplift.json;

/// Format of CSV text, for reading and writing. See [Csv.Io] for how to use it.
///
/// The separator is one ASCII character, because the reader looks for a single byte. It cannot be a character with
/// another meaning in CSV: `"`, `\r` or `\n`. It cannot be a letter, a digit, `+`, `-` or `.` either, because numbers
/// and booleans are written without quotes.
///
/// @param separator Character between the cells of a row
public record CsvFormat(char separator) {
    public static final CsvFormat COMMA = new CsvFormat(',');
    public static final CsvFormat SEMICOLON = new CsvFormat(';');
    /// Tabs between cells, with the same quotes as other CSV. Escapes such as `\t` are not supported
    public static final CsvFormat TAB = new CsvFormat('\t');
    public static final CsvFormat DEFAULT = COMMA;

    public CsvFormat {
        if (separator >= 0x80 || Character.isLetterOrDigit(separator) || RESERVED.indexOf(separator) >= 0) {
            throw new IllegalArgumentException(
                    "Not a valid separator: `" + separator + "` (code " + (int) separator + ")");
        }
    }

    private static final String RESERVED = "\"\r\n+-.";
}
