package com.github.kjetilv.uplift.json;

import com.github.kjetilv.uplift.json.io.csv.AbstractCsvIo;
import com.github.kjetilv.uplift.json.io.csv.CsvTokens;
import java.util.List;
import java.util.Map;

/// Reads CSV of one input type, with the [CsvTokens] token stream and the same [Callbacks] as [JsonIo], and writes
/// plain values as CSV to one output type. Get an instance from [Csv.Io].
///
/// - `parse` gives one line to the callbacks, as a JSON array. It fails if there is more than one line
/// - `parseMulti` gives each line to the callbacks as a JSON array, and calls [Callbacks#line()] between lines
/// - `parseRecords` reads a header line, then gives each following line to the callbacks as a JSON object, and calls
///   [Callbacks#line()] between lines. As in [JsonIo], the [TokenResolver] of the callbacks decides the value types:
///   with a resolver, columns get the types of the fields they resolve to, and unknown columns are skipped. Without
///   one, every column is a field, see [CsvTokens]
///
/// `list`, `lists` and `maps` use these methods to read plain values:
///
/// - `list` reads one line into a list of values
/// - `lists` reads all lines into a list of values for each line
/// - `maps` reads a header line, and gives each following line as a map from column name to value
///
/// `list`, `lists` and `maps` build their values with the callbacks of a [JsonSession], as [JsonIo] does.
///
/// All methods read the whole input before they return. They do not close an input given to them. A
/// [java.nio.file.Path] is opened and closed by the method. The lists returned by `list`, `lists` and `maps` cannot
/// be changed, and can contain nulls. With the default session, the lists and maps for each line cannot be changed
/// either. With another session, they are as the session builds them.
///
/// `write` is the reverse of `list`, `lists` and `maps`. Values of the types that the reader gives (`String`,
/// `Boolean`, `Long`, `BigInteger` and `BigDecimal`) read back as equal values. Other number types read back as one of
/// these types.
///
/// @param <I> Input type
/// @param <O> Output type
public sealed interface CsvIo<I, O> permits AbstractCsvIo {

    /// Writes plain values as CSV, in UTF-8. The shape comes from the first element:
    ///
    /// - A list of maps gives a header row and one row per map, as `maps` reads. The keys of the first map are the
    ///   header. A header key that a later map does not have gives an empty cell. A key that is not in the header
    ///   throws [IllegalArgumentException]
    /// - A list of lists gives one row per list, with no header row, as `lists` reads
    /// - A list of other values gives one row, as `list` reads
    ///
    /// A cell can be null, a string, a number or a boolean. A string that the reader would read as another type,
    /// such as `"42"` or `"true"`, is quoted. A row with no cells, or with one empty cell, is a blank line, which the
    /// reader skips.
    ///
    /// @param object An [Iterable] of rows, or of the cells of one row
    /// @param out    Output. A [java.nio.file.Path] is created, or truncated if it exists, and then closed
    /// @return Number of bytes written, or chars for a [StringBuilder]
    /// @throws IllegalArgumentException If the object has no CSV form
    long write(Object object, O out);

    List<Object> list(I in);

    List<List<Object>> lists(I in);

    List<Map<String, Object>> maps(I in);

    Callbacks parse(I in, Callbacks callbacks);

    Callbacks parseMulti(I in, Callbacks callbacks);

    Callbacks parseRecords(I in, Callbacks callbacks);
}
