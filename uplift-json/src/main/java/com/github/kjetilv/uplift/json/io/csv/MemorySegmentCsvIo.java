package com.github.kjetilv.uplift.json.io.csv;

import module java.base;

import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.Sink;
import com.github.kjetilv.uplift.json.Sinks;
import com.github.kjetilv.uplift.json.io.common.MemorySegmentOutputStream;
import com.github.kjetilv.uplift.json.io.source.ByteInput;

/// Reads CSV from a memory segment, in chunks, and writes CSV into a memory segment.
///
/// A write starts at offset 0 of the segment, and returns the number of bytes written. If the CSV does not fit, the
/// write throws, and the start of the segment can contain a part of the CSV. To write from another offset, write to
/// a [slice][MemorySegment#asSlice(long)] of the segment.
public final class MemorySegmentCsvIo extends AbstractCsvIo<MemorySegment, MemorySegment> {

    public MemorySegmentCsvIo() {
        this(null, null);
    }

    public MemorySegmentCsvIo(JsonSession jsonSession, CsvFormat format) {
        super(jsonSession, format);
    }

    @Override
    protected <T> T read(MemorySegment memorySegment, Function<CsvSource, T> parse) {
        return parse.apply(new InputCsvSource(ByteInput.of(memorySegment)));
    }

    @Override
    protected long sink(MemorySegment memorySegment, ToLongFunction<Sink> write) {
        try (var sink = Sinks.stream(new MemorySegmentOutputStream(memorySegment))) {
            return write.applyAsLong(sink);
        }
    }
}
