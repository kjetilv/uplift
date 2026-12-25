package com.github.kjetilv.uplift.json.io.csv;

import module java.base;

import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.Sink;
import com.github.kjetilv.uplift.json.Sinks;

/// Reads CSV from a byte array, and appends CSV to a byte array output stream
public final class ByteArrayCsvIo extends AbstractCsvIo<byte[], ByteArrayOutputStream> {

    public ByteArrayCsvIo() {
        this(null, null);
    }

    public ByteArrayCsvIo(JsonSession jsonSession, CsvFormat format) {
        super(jsonSession, format);
    }

    @Override
    protected <T> T read(byte[] bytes, Function<CsvSource, T> parse) {
        return parse.apply(new BytesCsvSource(bytes));
    }

    @Override
    protected long sink(ByteArrayOutputStream byteArrayOutputStream, ToLongFunction<Sink> write) {
        try (var sink = Sinks.stream(byteArrayOutputStream)) {
            return write.applyAsLong(sink);
        }
    }
}
