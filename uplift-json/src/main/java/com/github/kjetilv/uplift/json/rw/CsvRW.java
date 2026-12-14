package com.github.kjetilv.uplift.json.rw;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.JsonReader;
import com.github.kjetilv.uplift.json.events.CsvReader;

/// Reading of a record type from CSV. Generated for records annotated with `@CsvRecord`. A record that is also
/// annotated with `@JsonRecord` gets a class that implements both this and [JsonRW].
///
/// The readers read CSV with a header row, see [com.github.kjetilv.uplift.json.bytes.CsvTokens]. With
/// `read(source, consumer)`, the consumer gets one record per data row. `read(source)` is for input with at most
/// one data row.
///
/// @param <T> Type of record
public interface CsvRW<T extends Record> {

    /// Copies the whole string to UTF-8 bytes before it reads. Use [#csvChunkedReader()] to allocate less.
    default JsonReader<String, T> csvReader() {
        return CsvReader.ofString(callbacks());
    }

    /// Encodes the string to UTF-8 one window at a time, so the whole document is never copied. This allocates
    /// less than [#csvReader()] for a long string, but it is slower.
    default JsonReader<String, T> csvChunkedReader() {
        return CsvReader.ofStringChunked(callbacks());
    }

    default JsonReader<byte[], T> csvBytesReader() {
        return CsvReader.ofBytes(callbacks());
    }

    /// @return Reader for a stream. The reader does not close the stream
    default JsonReader<InputStream, T> csvStreamReader() {
        return CsvReader.ofStream(callbacks());
    }

    /// @param length Number of bytes to read. The reader never reads past this
    /// @return Reader for a channel. The reader does not close the channel
    default JsonReader<ReadableByteChannel, T> csvChannelReader(long length) {
        return CsvReader.ofChannel(callbacks(), length);
    }

    /// @return Reader for a file. The reader opens and closes the file
    default JsonReader<Path, T> csvFileReader() {
        return CsvReader.ofFile(callbacks());
    }

    // LAZY STREAMS
    //
    // One record per data row. Each row is read when the stream asks for the next record, so a short-circuiting
    // operation such as `limit` stops reading. A row that is not valid throws ReadException from the stream
    // operation that reads it.

    /// The stream holds the file open. Close the stream to close the file:
    ///
    /// ```java
    /// try (var rows = TradeRW.INSTANCE.csvStream(path)) {
    ///     rows.filter(Trade::settled).forEach(this::process);
    /// }
    /// ```
    ///
    /// @param path File
    /// @return Stream of records
    /// @throws UncheckedIOException If the file cannot be opened
    default Stream<T> csvStream(Path path) {
        return CsvReader.stream(callbacks(), path);
    }

    /// @param source Input stream. Closing the returned stream does not close it
    /// @return Stream of records
    default Stream<T> csvStream(InputStream source) {
        return CsvReader.stream(callbacks(), source);
    }

    /// @param source Channel. Closing the returned stream does not close it
    /// @param length Number of bytes to read. The stream never reads past this
    /// @return Stream of records
    default Stream<T> csvStream(ReadableByteChannel source, long length) {
        return CsvReader.stream(callbacks(), source, length);
    }

    /// @param source UTF-8 bytes, scanned in place. Do not change them while the stream is in use
    /// @return Stream of records
    default Stream<T> csvStream(byte[] source) {
        return CsvReader.stream(callbacks(), source);
    }

    // Implementor responsibilities

    /// @return Factory for callbacks that build one record, and give it to the consumer
    Function<Consumer<T>, Callbacks> callbacks();
}
