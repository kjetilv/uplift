package com.github.kjetilv.uplift.json.io.csv;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.Sink;
import com.github.kjetilv.uplift.json.Sinks;

/// Reads CSV from a string, and appends CSV to a string builder. The whole string is copied to UTF-8 bytes before
/// it is read.
public final class StringCsvIo extends AbstractCsvIo<String, StringBuilder> {

    public StringCsvIo() {
        this(null, null);
    }

    public StringCsvIo(JsonSession jsonSession, CsvFormat format) {
        super(jsonSession, format);
    }

    @Override
    protected <T> T read(String string, Function<CsvSource, T> parse) {
        return parse.apply(
                new BytesCsvSource(Objects.requireNonNull(string, "source").getBytes(UTF_8)));
    }

    @Override
    protected long sink(StringBuilder stringBuilder, ToLongFunction<Sink> write) {
        try (var sink = Sinks.string(stringBuilder)) {
            return write.applyAsLong(sink);
        }
    }
}
