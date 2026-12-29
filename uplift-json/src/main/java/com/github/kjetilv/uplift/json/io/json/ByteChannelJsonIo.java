package com.github.kjetilv.uplift.json.io.json;

import module java.base;

import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.io.Sinks;
import com.github.kjetilv.uplift.json.io.source.ChannelIntSource;
import com.github.kjetilv.uplift.json.rw.records.ChannelRecordReader;

/// Reads JSON from a channel, and writes JSON to a channel.
///
/// A read continues until the end of the channel, because the parser must see the end to know that nothing
/// follows the value. A channel that stays open without more data, such as a socket with keep-alive, makes
/// the read wait. To read a known number of bytes, use
/// [ChannelRecordReader].
///
/// The channel must be in blocking mode. A non-blocking channel gives an [IllegalArgumentException].
///
/// The charset applies only to writes. Reads are always UTF-8.
public final class ByteChannelJsonIo extends AbstractJsonIo<ReadableByteChannel, WritableByteChannel> {
    private final Charset charset;

    public ByteChannelJsonIo() {
        this(null, null);
    }

    public ByteChannelJsonIo(ReadSession readSession, Charset charset) {
        super(readSession);
        this.charset = charset;
    }

    @Override
    protected Sink bytesSink(WritableByteChannel writableByteChannel) {
        return Sinks.channel(writableByteChannel, charset);
    }

    @Override
    protected BytesSource bytesSource(ReadableByteChannel readableByteChannel) {
        if (readableByteChannel instanceof SelectableChannel selectable && !selectable.isBlocking()) {
            throw new IllegalArgumentException("Channel is not in blocking mode: " + readableByteChannel);
        }
        return new ChannelIntSource(readableByteChannel, Long.MAX_VALUE);
    }
}
