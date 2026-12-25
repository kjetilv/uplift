package com.github.kjetilv.uplift.json.io.csv;

import module java.base;

import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.Sink;
import com.github.kjetilv.uplift.json.Sinks;
import com.github.kjetilv.uplift.json.io.common.ByteBufferOutputStream;
import com.github.kjetilv.uplift.json.io.source.ByteInput;

/// Reads CSV from a byte buffer, and writes CSV into a byte buffer.
///
/// A read is from the position to the limit of the buffer. The position does not change.
///
/// A write starts at the position of the buffer, and moves the position to the end of the CSV. If the CSV does not
/// fit, or the write fails for another reason, the position goes back to where it was, and the exception is thrown.
public final class ByteBufferCsvIo extends AbstractCsvIo<ByteBuffer, ByteBuffer> {

    public ByteBufferCsvIo() {
        this(null, null);
    }

    public ByteBufferCsvIo(JsonSession jsonSession, CsvFormat format) {
        super(jsonSession, format);
    }

    @Override
    protected <T> T read(ByteBuffer byteBuffer, Function<CsvSource, T> parse) {
        return parse.apply(new InputCsvSource(ByteInput.of(byteBuffer)));
    }

    @Override
    protected long sink(ByteBuffer byteBuffer, ToLongFunction<Sink> write) {
        var start = byteBuffer.position();
        try (var sink = Sinks.stream(new ByteBufferOutputStream(byteBuffer))) {
            return write.applyAsLong(sink);
        } catch (RuntimeException e) {
            byteBuffer.position(start);
            throw e;
        }
    }
}
