package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.bytes.InputStreamIntsBytesSource;

final class StreamJsonIo extends AbstractJsonIo<InputStream, OutputStream> {

    StreamJsonIo() {
        this(null);
    }

    StreamJsonIo(JsonSession jsonSession) {
        super(jsonSession);
    }

    @Override
    protected Sink bytesSink(OutputStream outputStream) {
        return Sink.stream(outputStream);
    }

    @Override
    protected BytesSource bytesSource(InputStream inputStream) {
        return new InputStreamIntsBytesSource(inputStream);
    }
}
