package com.github.kjetilv.uplift.json;

import com.github.kjetilv.uplift.json.io.json.AbstractJsonIo;
import java.util.List;
import java.util.Map;

public sealed interface JsonIo<I, O> permits AbstractJsonIo {

    /// Writes the object as JSON
    ///
    /// @param object Object
    /// @param out    Output
    /// @return Length of the JSON: bytes for a byte output, chars for a char output
    long write(Object object, O out);

    Map<String, Object> map(I in);

    List<?> array(I in);

    Object read(I in);

    Callbacks parse(I in, Callbacks callbacks);

    Callbacks parseMulti(I in, Callbacks callbacks);
}
