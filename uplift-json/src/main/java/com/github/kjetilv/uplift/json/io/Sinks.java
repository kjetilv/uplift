package com.github.kjetilv.uplift.json.io;

import module java.base;

import com.github.kjetilv.uplift.json.io.sink.ByteChannelSink;
import com.github.kjetilv.uplift.json.io.sink.StreamSink;
import com.github.kjetilv.uplift.json.io.sink.StringSink;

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
