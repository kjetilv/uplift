package com.github.kjetilv.uplift.json.io.source;

import module java.base;

/// Input from the next `len` bytes of a channel. Never reads past `len` bytes.
final class ChannelInput implements ByteInput {
    private final ReadableByteChannel channel;
    private final long len;
    private long consumed;

    ChannelInput(ReadableByteChannel channel, long len) {
        this.channel = Objects.requireNonNull(channel, "channel");
        if (len < 0) {
            throw new IllegalArgumentException("len must be >= 0: " + len);
        }
        this.len = len;
    }

    @Override
    public int read(byte[] dst, int offset, int length) {
        var remaining = len - consumed;
        if (remaining <= 0) {
            return -1;
        }
        int read;
        try {
            read = channel.read(ByteBuffer.wrap(dst, offset, (int) Math.min(length, remaining)));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to read from " + channel, e);
        }
        if (read > 0) {
            consumed += read;
        }
        return read;
    }
}
