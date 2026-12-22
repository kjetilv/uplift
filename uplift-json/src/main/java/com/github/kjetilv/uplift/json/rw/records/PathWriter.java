package com.github.kjetilv.uplift.json.rw.records;

import static java.nio.file.StandardOpenOption.CREATE_NEW;
import static java.nio.file.StandardOpenOption.WRITE;

import module java.base;

import com.github.kjetilv.uplift.json.rw.RecordWriter;

public final class PathWriter<R extends Record> implements RecordWriter<Path, R, Path> {
    private final Path path;
    private final RecordWriter<?, R, WritableByteChannel> writer;
    private final OpenOption[] openOptions;

    public PathWriter(RecordWriter<?, R, WritableByteChannel> writer, Path path, OpenOption... openOptions) {
        this.path = path == null ? tmp() : path;
        this.writer = writer;
        this.openOptions = openOptions;
    }

    @Override
    public Path write(R r) {
        return doWrite(r, path, WRITE);
    }

    @Override
    public Path write(R r, Path out) {
        return doWrite(r, out, WRITE, CREATE_NEW);
    }

    private Path doWrite(R r, Path out, OpenOption... defaults) {
        try (var channel = Files.newByteChannel(out, resolveOptions(defaults))) {
            writer.write(r, channel);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return out;
    }

    private OpenOption[] resolveOptions(OpenOption... defaults) {
        return this.openOptions.length == 0 ? defaults : this.openOptions;
    }

    private static Path tmp() {
        try {
            return Files.createTempFile(UUID.randomUUID().toString(), ".json");
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create a temp file", e);
        }
    }
}
