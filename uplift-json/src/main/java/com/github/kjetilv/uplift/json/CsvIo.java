package com.github.kjetilv.uplift.json;

import java.util.List;
import java.util.Map;

public interface CsvIo<I, O> {

    List<Object> list(I in);

    List<List<Object>> lists(I in);

    List<Map<String, Object>> maps(I in);

    Callbacks parse(I in, Callbacks callbacks);

    Callbacks parseRecords(I in, Callbacks callbacks);

    Callbacks parseMulti(I in, Callbacks callbacks);
}
