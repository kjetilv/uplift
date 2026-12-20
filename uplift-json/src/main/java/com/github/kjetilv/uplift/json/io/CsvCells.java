package com.github.kjetilv.uplift.json.io;

import com.github.kjetilv.uplift.json.Sink;

/// Writes CSV cells for sinks that encode long strings themselves, see [Sink#acceptCsv(String)]. A short cell
/// without quotes goes to [Sink#accept(String)]. Other text goes to the sink's encoder, in the parts between
/// quotes, so that each quote can be doubled without a copy of the string.
final class CsvCells {
    /// @param sink    Sink
    /// @param value   Cell value, not empty
    /// @param encoder Encoder for the sink
    static void write(Sink sink, String value, Encoder encoder) {
        if (!Sink.csvQuoted(value)) {
            if (value.length() <= SHORT_LENGTH) {
                sink.accept(value);
            } else {
                encoder.encode(value, 0, value.length());
            }
            return;
        }
        sink.accept('"');
        var start = 0;
        for (var quote = value.indexOf('"'); quote >= 0; quote = value.indexOf('"', start)) {
            encoder.encode(value, start, quote + 1);
            sink.accept('"');
            start = quote + 1;
        }
        encoder.encode(value, start, value.length());
        sink.accept('"');
    }

    private CsvCells() {}

    /// Up to this length, [Sink#accept(String)] is used for a cell without quotes
    private static final int SHORT_LENGTH = 32;

    /// Encodes a range of a string, in the sink's charset
    @FunctionalInterface
    interface Encoder {
        /// @param string String
        /// @param from   Start index
        /// @param to     End index, exclusive
        void encode(String string, int from, int to);
    }
}
