package com.github.kjetilv.uplift.json.rw.records;

import module java.base;

import com.github.kjetilv.uplift.json.rw.RecordReader;

public final class PathReader<R extends Record> implements RecordReader<Path, R> {
    private final LongFunction<RecordReader<ReadableByteChannel, R>> reader;

    public PathReader(LongFunction<RecordReader<ReadableByteChannel, R>> reader) {
        this.reader = reader;
    }

    @Override
    public R read(Path source) {
        long size;
        try {
            size = Files.size(source);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to find size of " + source, e);
        }
        if (size < 2) { // Need at least `{}` for an object
            throw new IllegalArgumentException("Empty or short file (" + size + " bytes): " + source);
        }
        try (var channel = Files.newByteChannel(source)) {
            return reader.apply(size).read(channel);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to read from " + source + " (" + size + " bytes)", e);
        }
    }

    @Override
    public void read(Path source, Consumer<R> set) {
        set.accept(read(source));
    }
}
