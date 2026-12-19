package com.github.kjetilv.uplift.json.rw;

import module java.base;

final class PathReader<R extends Record> implements JsonReader<Path, R> {
    private final LongFunction<JsonReader<ReadableByteChannel, R>> reader;

    PathReader(LongFunction<JsonReader<ReadableByteChannel, R>> reader) {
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
