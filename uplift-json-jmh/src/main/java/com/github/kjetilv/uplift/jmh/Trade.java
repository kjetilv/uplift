package com.github.kjetilv.uplift.jmh;

import com.github.kjetilv.uplift.json.anno.JsonRecord;

/// One row of the CSV benchmark data, see [CsvReadBenchmark]
@JsonRecord
public record Trade(long id, String symbol, String description, int quantity, double price, boolean settled) {}
