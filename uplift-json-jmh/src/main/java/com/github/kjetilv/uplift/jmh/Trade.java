package com.github.kjetilv.uplift.jmh;

import com.github.kjetilv.uplift.json.anno.CsvRecord;

/// One row of the CSV benchmark data, see [CsvReadBenchmark]
@CsvRecord
public record Trade(long id, String symbol, String description, int quantity, double price, boolean settled) {}
