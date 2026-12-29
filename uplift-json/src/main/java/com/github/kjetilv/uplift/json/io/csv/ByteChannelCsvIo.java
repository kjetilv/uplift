package com.github.kjetilv.uplift.json.io.csv;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.io.sink.BufferedByteChannelSink;
import com.github.kjetilv.uplift.json.io.source.ByteInput;

/// Reads CSV from a channel, in chunks, and writes CSV to a channel, through a buffer. The channels are not closed.
///
/// A read continues until the end of the channel. A channel that stays open without more data, such as a socket with
/// keep-alive, makes the read wait.
///
/// The channel must be in blocking mode. A non-blocking channel gives an [IllegalArgumentException].
public final class ByteChannelCsvIo extends AbstractCsvIo<ReadableByteChannel, WritableByteChannel> {

    public ByteChannelCsvIo() {
        this(null, null);
    }

    public ByteChannelCsvIo(ReadSession readSession, CsvFormat format) {
        super(readSession, format);
    }

    @Override
    protected CsvSource source(ReadableByteChannel readableByteChannel) {
        if (readableByteChannel instanceof SelectableChannel selectable && !selectable.isBlocking()) {
            throw new IllegalArgumentException("Channel is not in blocking mode: " + readableByteChannel);
        }
        return new InputCsvSource(ByteInput.of(readableByteChannel, Long.MAX_VALUE));
    }

    @Override
    protected long sink(WritableByteChannel writableByteChannel, ToLongFunction<Sink> write) {
        try (var sink = new BufferedByteChannelSink(writableByteChannel, UTF_8, BUFFER_SIZE)) {
            return write.applyAsLong(sink);
        }
    }

    private static final int BUFFER_SIZE = 8192;
}
