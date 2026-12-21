package com.github.kjetilv.uplift.json.io;

import com.github.kjetilv.uplift.json.Sink;

/// Writes CSV cells for sinks that encode long strings themselves, see [Sink#acceptCsv(String)]. A short cell
/// without quotes goes to [Sink#accept(String)]. Other text goes to the sink's encoder, in the parts between
/// quotes, so that each quote can be doubled without a copy of the string.
final class CsvCells {
    private CsvCells() {}
}
