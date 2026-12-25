package com.github.kjetilv.uplift.json.io.csv;

import module java.base;

import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.Sink;
import com.github.kjetilv.uplift.json.Sinks;
import com.github.kjetilv.uplift.json.io.source.ByteInput;

/// Reads CSV from a channel, in chunks, and writes CSV to a channel. The channels are not closed.
///
/// A read continues until the end of the channel. A channel that stays open without more data, such as a socket with
/// keep-alive, makes the read wait.
///
/// The channel must be in blocking mode. A non-blocking channel gives an [IllegalArgumentException].
public final class ByteChannelCsvIo extends AbstractCsvIo<ReadableByteChannel, WritableByteChannel> {

    public ByteChannelCsvIo() {
        this(null, null);
    }

    public ByteChannelCsvIo(JsonSession jsonSession, CsvFormat format) {
        super(jsonSession, format);
    }

    @Override
    protected <T> T read(ReadableByteChannel readableByteChannel, Function<CsvSource, T> parse) {
        if (readableByteChannel instanceof SelectableChannel selectable && !selectable.isBlocking()) {
            throw new IllegalArgumentException("Channel is not in blocking mode: " + readableByteChannel);
        }
        return parse.apply(new InputCsvSource(ByteInput.of(readableByteChannel, Long.MAX_VALUE)));
    }

    @Override
    protected long sink(WritableByteChannel writableByteChannel, ToLongFunction<Sink> write) {
        try (var sink = Sinks.channel(writableByteChannel)) {
            return write.applyAsLong(sink);
        }
    }
}
