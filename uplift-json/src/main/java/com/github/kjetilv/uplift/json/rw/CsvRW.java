package com.github.kjetilv.uplift.json.rw;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.CsvWriter;
import com.github.kjetilv.uplift.json.JsonReader;
import com.github.kjetilv.uplift.json.ObjectWriter;
import com.github.kjetilv.uplift.json.events.CsvRecordReader;
import com.github.kjetilv.uplift.json.events.CsvRecordWriter;

/// Reading and writing of a record type as CSV. Generated for records annotated with `@CsvRecord`. A record that is
/// also
/// annotated with `@JsonRecord` gets a class that implements both this and [JsonRW].
///
/// The readers read CSV with a header row, see [com.github.kjetilv.uplift.json.bytes.CsvTokens]. With
/// `read(source, consumer)`, the consumer gets one record per data row. `read(source)` is for input with at most
/// one data row.
///
/// The writers write a header row and one row per record, see [CsvWriter] and
/// [com.github.kjetilv.uplift.json.io.CsvFieldEvents]. The output can be read back with the readers.
///
/// @param <T> Type of record
public interface CsvRW<T extends Record> {
    /// Copies the whole string to UTF-8 bytes before it reads. Use [#csvChunkedReader()] to allocate less.
    default JsonReader<String, T> csvReader() {
        return CsvRecordReader.ofString(callbacks());
    }

    /// Encodes the string to UTF-8 one window at a time, so the whole document is never copied. This allocates
    /// less than [#csvReader()] for a long string, but it is slower.
    default JsonReader<String, T> csvChunkedReader() {
        return CsvRecordReader.ofStringChunked(callbacks());
    }

    default JsonReader<byte[], T> csvBytesReader() {
        return CsvRecordReader.ofBytes(callbacks());
    }

    /// @return Reader for a stream. The reader does not close the stream
    default JsonReader<InputStream, T> csvStreamReader() {
        return CsvRecordReader.ofStream(callbacks());
    }

    /// @param length Number of bytes to read. The reader never reads past this
    /// @return Reader for a channel. The reader does not close the channel
    default JsonReader<ReadableByteChannel, T> csvChannelReader(long length) {
        return CsvRecordReader.ofChannel(callbacks(), length);
    }

    /// @return Reader for a file. The reader opens and closes the file
    default JsonReader<Path, T> csvFileReader() {
        return CsvRecordReader.ofFile(callbacks());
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
        return CsvRecordReader.stream(callbacks(), path);
    }

    /// @param source Input stream. Closing the returned stream does not close it
    /// @return Stream of records
    default Stream<T> csvStream(InputStream source) {
        return CsvRecordReader.stream(callbacks(), source);
    }

    /// @param source Channel. Closing the returned stream does not close it
    /// @param length Number of bytes to read. The stream never reads past this
    /// @return Stream of records
    default Stream<T> csvStream(ReadableByteChannel source, long length) {
        return CsvRecordReader.stream(callbacks(), source, length);
    }

    /// @param source UTF-8 bytes, scanned in place. Do not change them while the stream is in use
    /// @return Stream of records
    default Stream<T> csvStream(byte[] source) {
        return CsvRecordReader.stream(callbacks(), source);
    }

    /// @param out Output. The writer appends to it
    /// @return Writer
    default CsvWriter<T> csvWriter(StringBuilder out) {
        return CsvRecordWriter.of(objectWriter(), out);
    }

    /// @param out Output. Closing the writer flushes to it, and does not close it
    /// @return Writer
    default CsvWriter<T> csvWriter(OutputStream out) {
        return CsvRecordWriter.of(objectWriter(), out);
    }

    /// @param out Output. Closing the writer flushes to it, and does not close it
    /// @return Writer
    default CsvWriter<T> csvWriter(WritableByteChannel out) {
        return CsvRecordWriter.of(objectWriter(), out);
    }

    /// @param path    File. Closing the writer closes it
    /// @param options Options for opening the file. With none, the file is created, or truncated if it exists
    /// @return Writer
    default CsvWriter<T> csvWriter(Path path, OpenOption... options) {
        return CsvRecordWriter.of(objectWriter(), path, options);
    }

    /// For a [Collection], the output is sized after the first record: the header and the first row are assumed to
    /// have the same length, and every row to be that long, with some room to spare. This avoids most of the copies
    /// when the builder grows.
    ///
    /// @param records Records
    /// @return CSV with a header row and one row per record. Empty if there are no records
    default String csvString(Iterable<? extends T> records) {
        var out = new StringBuilder(1024);
        try (var writer = csvWriter(out)) {
            var iterator = records.iterator();
            if (iterator.hasNext()) {
                writer.accept(iterator.next());
                if (records instanceof Collection<?> collection) {
                    var estimate = out.length() / 2L * (collection.size() + 1) * 5 / 4;
                    out.ensureCapacity((int) Math.min(estimate, Integer.MAX_VALUE - 16));
                }
                iterator.forEachRemaining(writer);
            }
        }
        return out.toString();
    }

    // Implementor responsibilities

    /// @return Factory for callbacks that build one record, and give it to the consumer
    Function<Consumer<T>, Callbacks> callbacks();

    /// @return Writer that gives the fields of one record as events
    ObjectWriter<T> objectWriter();
}
