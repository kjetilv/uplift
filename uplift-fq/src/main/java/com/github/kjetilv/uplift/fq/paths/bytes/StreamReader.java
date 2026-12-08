package com.github.kjetilv.uplift.fq.paths.bytes;

import static java.util.Objects.requireNonNull;

import module java.base;

import com.github.kjetilv.uplift.fq.paths.Reader;

public final class StreamReader implements Reader<byte[]> {

    private final Path path;

    private final InputStream inputStream;

    private final BytesSplitter bytesSplitter;

    public StreamReader(Path path, InputStream inputStream, int bufferSize) {
        this.path = requireNonNull(path, "path");
        this.inputStream = requireNonNull(inputStream, "inputStream");
        this.bytesSplitter = new BytesSplitter(inputStream, '\n', bufferSize);
    }

    StreamReader(Path path, InputStream inputStream) {
        this(path, inputStream, 0);
    }

    @Override
    public void close() {
        try {
            inputStream.close();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to close", e);
        }
    }

    @Override
    public byte[] read() {
        return bytesSplitter.next();
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + path.getFileName() + "]";
    }
}
