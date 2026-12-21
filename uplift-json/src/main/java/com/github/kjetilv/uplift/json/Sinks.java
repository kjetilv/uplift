package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.io.ByteChannelSink;
import com.github.kjetilv.uplift.json.io.StreamSink;
import com.github.kjetilv.uplift.json.io.StringSink;

public final class Sinks {
    public static Sink stream(OutputStream outputStream) {
        return stream(outputStream, null);
    }

    public static Sink stream(OutputStream outputStream, Charset charset) {
        return new StreamSink(outputStream, charset);
    }

    public static Sink string(StringBuilder stringBuilder) {
        return new StringSink(stringBuilder);
    }

    public static Sink channel(WritableByteChannel byteChannel) {
        return channel(byteChannel, null);
    }

    public static Sink channel(WritableByteChannel byteChannel, Charset charset) {
        return new ByteChannelSink(byteChannel, charset);
    }

    private Sinks() {}
}
