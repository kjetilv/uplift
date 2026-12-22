package com.github.kjetilv.uplift.json.io.source;

import module java.base;

/// Source over the next `len` bytes of a channel, read in chunks. Never reads past `len` bytes.
public final class ChannelIntSource extends AbstractIntsBytesSource {
    public ChannelIntSource(ReadableByteChannel channel, long len) {
        super(ByteInput.of(channel, len));
    }
}
