package com.github.kjetilv.uplift.json.events;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.StandardOpenOption.CREATE;
import static java.nio.file.StandardOpenOption.TRUNCATE_EXISTING;
import static java.nio.file.StandardOpenOption.WRITE;

import module java.base;

import com.github.kjetilv.uplift.json.CsvWriter;
import com.github.kjetilv.uplift.json.ObjectWriter;
import com.github.kjetilv.uplift.json.io.BufferedByteChannelSink;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.rw.CsvFieldEvents;

/// Writes records as CSV rows with the generated [ObjectWriter] and [CsvFieldEvents], in UTF-8.
///
/// @param <R> Type of record
public final class CsvRecordWriter<R extends Record> implements CsvWriter<R> {
    /// @param objectWriter Writer for the record type
    /// @param out          Output. The writer appends to it
    /// @param <R>          Type of record
    /// @return Writer
    public static <R extends Record> CsvWriter<R> of(ObjectWriter<R> objectWriter, StringBuilder out) {
        return new CsvRecordWriter<>(objectWriter, Sink.string(out), null);
    }

    /// @param objectWriter Writer for the record type
    /// @param out          Output. [#close()] flushes the writer's buffer to it, and does not close it
    /// @param <R>          Type of record
    /// @return Writer
    public static <R extends Record> CsvWriter<R> of(ObjectWriter<R> objectWriter, OutputStream out) {
        return new CsvRecordWriter<>(objectWriter, Sink.stream(out, UTF_8), null);
    }

    /// @param objectWriter Writer for the record type
    /// @param out          Output. [#close()] flushes the writer's buffer to it, and does not close it
    /// @param <R>          Type of record
    /// @return Writer
    public static <R extends Record> CsvWriter<R> of(ObjectWriter<R> objectWriter, WritableByteChannel out) {
        return new CsvRecordWriter<>(objectWriter, channelSink(out), null);
    }

    /// @param objectWriter Writer for the record type
    /// @param path         File. [#close()] closes it
    /// @param options      Options for opening the file. With none, the file is created, or truncated if it exists
    /// @param <R>          Type of record
    /// @return Writer
    public static <R extends Record> CsvWriter<R> of(ObjectWriter<R> objectWriter, Path path, OpenOption... options) {
        FileChannel channel;
        try {
            channel = FileChannel.open(path, options.length == 0 ? DEFAULT_OPTIONS : Set.of(options));
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to open " + path, e);
        }
        return new CsvRecordWriter<>(objectWriter, channelSink(channel), channel);
    }

    private final ObjectWriter<R> objectWriter;
    private final Sink sink;
    private final Closeable opened;
    private final CsvFieldEvents events;
    private boolean started;

    private CsvRecordWriter(ObjectWriter<R> objectWriter, Sink sink, Closeable opened) {
        this.objectWriter = Objects.requireNonNull(objectWriter, "objectWriter");
        this.sink = sink;
        this.opened = opened;
        this.events = new CsvFieldEvents(sink);
    }

    @Override
    public void accept(R record) {
        Objects.requireNonNull(record, "record");
        if (!started) {
            events.header();
            objectWriter.write(record, events);
            started = true;
        }
        objectWriter.write(record, events);
    }

    @Override
    public void close() {
        try {
            sink.close();
        } finally {
            if (opened != null) {
                try {
                    opened.close();
                } catch (IOException e) {
                    throw new UncheckedIOException("Failed to close " + opened, e);
                }
            }
        }
    }

    private static final Set<OpenOption> DEFAULT_OPTIONS = Set.of(CREATE, TRUNCATE_EXISTING, WRITE);
    private static final int BUFFER_SIZE = 8192;

    private static Sink channelSink(WritableByteChannel channel) {
        return new BufferedByteChannelSink(channel, UTF_8, BUFFER_SIZE);
    }
}
