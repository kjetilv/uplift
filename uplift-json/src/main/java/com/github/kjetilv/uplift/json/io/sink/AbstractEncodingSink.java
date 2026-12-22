package com.github.kjetilv.uplift.json.io.sink;

import module java.base;

public abstract sealed class AbstractEncodingSink extends AbstractSink permits ByteChannelSink, StreamSink {
    private final Charset charset;
    private final boolean utf8;

    public AbstractEncodingSink(Charset charset) {
        this.charset = charset == null ? StandardCharsets.UTF_8 : charset;
        this.utf8 = this.charset.equals(StandardCharsets.UTF_8);
    }

    boolean isUtf8() {
        return utf8;
    }

    Charset charset() {
        return charset;
    }
}
