package com.github.kjetilv.uplift.json;

import com.github.kjetilv.uplift.json.io.json.AbstractJsonIo;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;

public sealed interface JsonIo<I, O> permits AbstractJsonIo {

    /// Writes the object as JSON
    ///
    /// @param object Object
    /// @param out    Output
    /// @return Length of the JSON: bytes for a byte output, chars for a char output
    long write(Object object, O out);

    Map<String, Object> map(I in);

    List<?> array(I in);

    Object object(I in);

    Callbacks parse(I in, Callbacks callbacks);

    /// Parses a series of JSON values, and calls [Callbacks#line()] between them. Gives back the callbacks if there are
    /// no values.
    Callbacks parseMulti(I in, Callbacks callbacks);

    /// Lazy stream of plain values of any type, built with the callbacks of the [ReadSession]. A JSON `null` gives a
    /// null element. See [#stream(Object, Function)] for the rules.
    ///
    /// @param in Input. Closing the returned stream does not close it
    /// @return Stream of values
    Stream<Object> objects(I in);

    /// As [#objects(Object)], for a series of JSON objects. Any other value is invalid, also `null`, and gives a
    /// [ReadException].
    ///
    /// @param in Input. Closing the returned stream does not close it
    /// @return Stream of maps
    Stream<Map<String, Object>> maps(I in);

    /// As [#objects(Object)], for a series of JSON arrays. Each array gives one list. Any other value is invalid, also
    /// `null`, and gives a [ReadException].
    ///
    /// @param in Input. Closing the returned stream does not close it
    /// @return Stream of lists
    Stream<List<?>> arrays(I in);

    /// Lazy stream of the results from a series of JSON values, such as JSON Lines. White space between the values is
    /// optional, so line ends have no special meaning. Empty input gives an empty stream.
    ///
    /// Each value is read when the stream asks for the next element, so a short-circuiting operation such as `limit`
    /// stops reading. Each value gets new callbacks, which must give exactly one result.
    ///
    /// The stream operation that reads an invalid value throws an exception. Do not use the stream after that. The
    /// exception is
    ///
    /// - [ReadException] if the input is not valid JSON
    /// - [ReadException] if the callbacks do not give exactly one result, for example if callbacks for a record get a
    ///   number, or an array of several objects
    /// - The exception from the callbacks, if they do not accept a value
    ///
    /// @param in        Input. Closing the returned stream does not close it
    /// @param callbacks Creates callbacks that give their result to the consumer
    /// @param <T>       Type of result
    /// @return Stream of results
    <T> Stream<T> stream(I in, Function<Consumer<T>, Callbacks> callbacks);
}
