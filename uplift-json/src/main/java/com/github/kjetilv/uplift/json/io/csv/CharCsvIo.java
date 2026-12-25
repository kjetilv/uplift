package com.github.kjetilv.uplift.json.io.csv;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.Sink;
import com.github.kjetilv.uplift.json.Sinks;
import com.github.kjetilv.uplift.json.io.common.CharBuffers;

/// Reads CSV from a char array, and writes CSV into a char buffer. The whole array is copied to UTF-8 bytes before
/// it is read.
///
/// A write starts at the position of the buffer, and moves the position to the end of the CSV. The CSV is written to
/// a [StringBuilder] first, and then copied into the buffer. If the CSV does not fit, the write throws
/// [BufferOverflowException], and the buffer does not change. To write into a part of a char array, use
/// [CharBuffer#wrap(char\[\], int, int)].
public final class CharCsvIo extends AbstractCsvIo<char[], CharBuffer> {

    public CharCsvIo() {
        this(null, null);
    }

    public CharCsvIo(JsonSession jsonSession, CsvFormat format) {
        super(jsonSession, format);
    }

    @Override
    protected <T> T read(char[] chars, Function<CsvSource, T> parse) {
        return parse.apply(new BytesCsvSource(new String(Objects.requireNonNull(chars, "chars")).getBytes(UTF_8)));
    }

    @Override
    protected long sink(CharBuffer charBuffer, ToLongFunction<Sink> write) {
        Objects.requireNonNull(charBuffer, "charBuffer");
        var stringBuilder = new StringBuilder();
        try (var sink = Sinks.string(stringBuilder)) {
            write.applyAsLong(sink);
        }
        return CharBuffers.putInto(stringBuilder, charBuffer);
    }
}
