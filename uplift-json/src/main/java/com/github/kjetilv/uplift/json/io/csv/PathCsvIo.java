package com.github.kjetilv.uplift.json.io.csv;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.StandardOpenOption.*;

import module java.base;

import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.io.sink.BufferedByteChannelSink;
import com.github.kjetilv.uplift.json.io.source.ByteInput;

/// Reads CSV from a file, in chunks, and writes CSV to a file. Each read or write opens the file, and closes it
/// when it ends. A lazy stream holds the file open until the stream is closed. A write creates the file, or truncates
/// it if it exists.
///
/// A file that cannot be opened gives an [UncheckedIOException], with the path in the message.
public final class PathCsvIo extends AbstractCsvIo<Path, Path> {

    public PathCsvIo() {
        this(null, null);
    }

    public PathCsvIo(ReadSession readSession, CsvFormat format) {
        super(readSession, format);
    }

    @Override
    protected CsvSource source(Path path) {
        try {
            var channel = FileChannel.open(Objects.requireNonNull(path, "path"), READ);
            try {
                return new InputCsvSource(ByteInput.of(channel, channel.size()), () -> close(channel, path));
            } catch (IOException e) {
                channel.close();
                throw e;
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read " + path, e);
        }
    }

    @Override
    protected long sink(Path path, ToLongFunction<Sink> write) {
        try (var channel = FileChannel.open(Objects.requireNonNull(path, "path"), CREATE, TRUNCATE_EXISTING, WRITE);
                var sink = new BufferedByteChannelSink(channel, UTF_8, BUFFER_SIZE)) {
            return write.applyAsLong(sink);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write " + path, e);
        }
    }

    private static final int BUFFER_SIZE = 8192;

    private static void close(Channel channel, Path path) {
        try {
            channel.close();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to close " + path, e);
        }
    }
}
