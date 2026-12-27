package com.github.kjetilv.uplift.json.io.csv;

import module java.base;

import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.Sink;
import com.github.kjetilv.uplift.json.Sinks;
import com.github.kjetilv.uplift.json.io.source.ByteInput;

/// Reads CSV from an input stream, in chunks, and writes CSV to an output stream. The streams are not closed.
public final class StreamCsvIo extends AbstractCsvIo<InputStream, OutputStream> {

    public StreamCsvIo() {
        this(null, null);
    }

    public StreamCsvIo(ReadSession readSession, CsvFormat format) {
        super(readSession, format);
    }

    @Override
    protected <T> T read(InputStream inputStream, Function<CsvSource, T> parse) {
        return parse.apply(new InputCsvSource(ByteInput.of(inputStream)));
    }

    @Override
    protected long sink(OutputStream outputStream, ToLongFunction<Sink> write) {
        try (var sink = Sinks.stream(outputStream)) {
            return write.applyAsLong(sink);
        }
    }
}
