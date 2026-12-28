package com.github.kjetilv.uplift.json.rw.records;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.Json;

/// Lazy stream of the records in a file with a series of JSON objects
public final class JsonFileStream {
    /// @param callbacks Callbacks
    /// @param path      File
    /// @param <R>       Type of record
    /// @return Stream of records, which holds the file open. Close the stream to close the file
    /// @throws UncheckedIOException If the file cannot be opened
    public static <R extends Record> Stream<R> of(Function<Consumer<R>, Callbacks> callbacks, Path path) {
        var channel = open(path);
        try {
            return Json.Io.channels().stream(channel, callbacks).onClose(() -> close(channel, path));
        } catch (RuntimeException e) {
            try {
                close(channel, path);
            } catch (RuntimeException closeFailure) {
                e.addSuppressed(closeFailure);
            }
            throw e;
        }
    }

    private JsonFileStream() {}

    private static ReadableByteChannel open(Path path) {
        try {
            return Files.newByteChannel(path);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to open " + path, e);
        }
    }

    private static void close(Channel channel, Path path) {
        try {
            channel.close();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to close " + path, e);
        }
    }
}
