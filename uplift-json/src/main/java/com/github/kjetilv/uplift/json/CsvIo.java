package com.github.kjetilv.uplift.json;

import com.github.kjetilv.uplift.json.io.TokenResolver;
import com.github.kjetilv.uplift.json.io.csv.AbstractCsvIo;
import com.github.kjetilv.uplift.json.io.csv.CsvTokens;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/// Reads CSV of one input type, with the [CsvTokens] token stream and the same [Callbacks] as [JsonIo], and writes
/// plain values as CSV to one output type. Get an instance from [Csv.Io].
///
/// - [`parse`][#parse(Object, Callbacks)] gives one line to the callbacks, as a JSON array. It fails if there is more
/// than one line
/// - [`parseMulti`][#parseMulti(Object, Callbacks)] gives each line to the callbacks as a JSON array, and calls
/// [Callbacks#line()] between lines
/// - [`parseRecords`][#parseRecords(Object, Callbacks)] reads a header line, then gives each following line to the
/// callbacks as a JSON object, and calls
///   [Callbacks#line()] between lines. As in [JsonIo], the [TokenResolver] of the callbacks decides the value types:
///   with a resolver, columns get the types of the fields they resolve to, and unknown columns are skipped. Without
///   one, every column is a field, see [CsvTokens]
///
/// [`list`][#list(Object)], [`lists`][#lists(Object)] and [`maps`][#maps(Object)]  use these methods to read plain
/// values:
///
/// - [`list`][#list(Object)] reads one line into a list of values
/// - [`lists`][#lists(Object)] gives a lazy stream with a list of values for each line
/// - [`maps`][#maps(Object)] reads a header line, and gives a lazy stream with a map from column name to value for each
///   following line
///
/// [`list`][#list(Object)], [`lists`][#lists(Object)] and [`maps`][#maps(Object)] build their values with the callbacks
/// of a [ReadSession], as [JsonIo] does. The lists and maps can contain nulls. With the default session, they cannot be
/// changed. With another session, they are as the session builds them.
///
/// The streams read a line when they are asked for the next element, so a short-circuiting operation such as `limit`
/// stops reading. A line that is not valid throws [ReadException] from the stream operation that reads it. Do not use
/// the stream after that. Do not change the input while a stream is in use.
///
/// The other methods read the whole input before they return.
///
/// No method closes an input given to it. A [java.nio.file.Path] is opened by the method. The streams hold the file
/// open:
/// close the stream, for example with try-with-resources, to close the file. The other methods close the file before
/// they return.
///
/// [`write`][#write(Object, Object)] is the reverse of [`list`][#list(Object)], [`lists`][#lists(Object)] and
/// [`maps`][#maps(Object)]. Values of
/// the types that the reader gives ([`String`][String],
/// [`Boolean`][Boolean], [`Long`][Long], [`BigInteger`][java.math.BigInteger] and [`BigDecimal`][java.math.BigDecimal])
/// read back as equal values. Other number types read back as one of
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

    /// @return List of values in a single-row input
    List<Object> list(I in);

    /// @param in Input. A [java.nio.file.Path] is open until the stream is closed
    /// @return Lazy stream with a list of values for each row
    Stream<List<Object>> lists(I in);

    /// Reads the header row before it returns
    ///
    /// @param in Input. A [java.nio.file.Path] is open until the stream is closed
    /// @return Lazy stream with a map from column name to value for each row after the header
    /// @throws ReadException If the header is not valid
    Stream<Map<String, Object>> maps(I in);

    Callbacks parse(I in, Callbacks callbacks);

    Callbacks parseMulti(I in, Callbacks callbacks);

    Callbacks parseRecords(I in, Callbacks callbacks);
}
