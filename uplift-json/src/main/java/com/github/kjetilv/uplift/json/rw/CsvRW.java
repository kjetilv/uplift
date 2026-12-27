package com.github.kjetilv.uplift.json.rw;

import module java.base;

import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.io.csv.CsvTokens;
import com.github.kjetilv.uplift.json.rw.csv.CsvFieldEvents;
import com.github.kjetilv.uplift.json.rw.csv.CsvFromObject;
import com.github.kjetilv.uplift.json.rw.records.CsvRecordReader;
import com.github.kjetilv.uplift.json.rw.records.CsvRecordWriter;

/// Reading and writing of a record type as CSV. Generated for records annotated with
/// [`@CsvRecord`][com.github.kjetilv.uplift.json.anno.CsvRecord]. A record that is
/// also
/// annotated with [`@JsonRecord`][com.github.kjetilv.uplift.json.anno.CsvRecord] gets a class that implements both this
/// and [JsonRW].
///
/// The readers read CSV with a header row, see [CsvTokens]. With
/// `read(source, consumer)`, the consumer gets one record per data row. `read(source)` is for input with at most
/// one data row.
///
/// The writers write a header row and one row per record, see [CsvWriter] and
/// [CsvFieldEvents]. The output can be read back with the readers.
///
/// Cells are separated by commas. Each method also has a form with a [CsvFormat], for another separator. A null
/// format means [CsvFormat#DEFAULT].
///
/// @param <R> Type of record
public interface CsvRW<R extends Record> extends RW<R> {

    @Override
    default <K, V> void read(Map<K, V> userMap, Consumer<R> set) {
        new CsvFromObject(callbacks().apply(set)).accept(userMap);
    }

    /// Copies the whole string to UTF-8 bytes before it reads. Use [#csvChunkedReader()] to allocate less.
    default RecordReader<String, R> csvReader() {
        return csvReader(null);
    }

    /// As [#csvReader()], with another format
    default RecordReader<String, R> csvReader(CsvFormat format) {
        return CsvRecordReader.ofString(callbacks(), format);
    }

    /// Encodes the string to UTF-8 one window at a time, so the whole document is never copied. This allocates
    /// less than [#csvReader()] for a long string, but it is slower.
    default RecordReader<String, R> csvChunkedReader() {
        return csvChunkedReader(null);
    }

    /// As [#csvChunkedReader()], with another format
    default RecordReader<String, R> csvChunkedReader(CsvFormat format) {
        return CsvRecordReader.ofStringChunked(callbacks(), format);
    }

    default RecordReader<byte[], R> csvBytesReader() {
        return csvBytesReader(null);
    }

    /// As [#csvBytesReader()], with another format
    default RecordReader<byte[], R> csvBytesReader(CsvFormat format) {
        return CsvRecordReader.ofBytes(callbacks(), format);
    }

    /// @return Reader for a stream. The reader does not close the stream
    default RecordReader<InputStream, R> csvStreamReader() {
        return csvStreamReader(null);
    }

    /// As [#csvStreamReader()], with another format
    default RecordReader<InputStream, R> csvStreamReader(CsvFormat format) {
        return CsvRecordReader.ofStream(callbacks(), format);
    }

    /// @param length Number of bytes to read. The reader never reads past this
    /// @return Reader for a channel. The reader does not close the channel
    default RecordReader<ReadableByteChannel, R> csvChannelReader(long length) {
        return csvChannelReader(length, null);
    }

    /// As [#csvChannelReader(long)], with another format
    default RecordReader<ReadableByteChannel, R> csvChannelReader(long length, CsvFormat format) {
        return CsvRecordReader.ofChannel(callbacks(), length, format);
    }

    /// @return Reader for a file. The reader opens and closes the file
    default RecordReader<Path, R> csvFileReader() {
        return csvFileReader(null);
    }

    /// As [#csvFileReader()], with another format
    default RecordReader<Path, R> csvFileReader(CsvFormat format) {
        return CsvRecordReader.ofFile(callbacks(), format);
    }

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
    default Stream<R> csvStream(Path path) {
        return csvStream(path, null);
    }
    // LAZY STREAMS
    //
    // One record per data row. Each row is read when the stream asks for the next record, so a short-circuiting
    // operation such as `limit` stops reading. A row that is not valid throws ReadException from the stream

    // operation that reads it.

    /// As [#csvStream(Path)], with another format
    default Stream<R> csvStream(Path path, CsvFormat format) {
        return CsvRecordReader.stream(callbacks(), path, format);
    }

    /// @param source Input stream. Closing the returned stream does not close it
    /// @return Stream of records
    default Stream<R> csvStream(InputStream source) {
        return csvStream(source, null);
    }

    /// As [#csvStream(InputStream)], with another format
    default Stream<R> csvStream(InputStream source, CsvFormat format) {
        return CsvRecordReader.stream(callbacks(), source, format);
    }

    /// @param source Channel. Closing the returned stream does not close it
    /// @param length Number of bytes to read. The stream never reads past this
    /// @return Stream of records
    default Stream<R> csvStream(ReadableByteChannel source, long length) {
        return csvStream(source, length, null);
    }

    /// As [#csvStream(ReadableByteChannel, long)], with another format
    default Stream<R> csvStream(ReadableByteChannel source, long length, CsvFormat format) {
        return CsvRecordReader.stream(callbacks(), source, length, format);
    }

    /// @param source UTF-8 bytes, scanned in place. Do not change them while the stream is in use
    /// @return Stream of records
    default Stream<R> csvStream(byte[] source) {
        return csvStream(source, null);
    }

    /// As [#csvStream(byte\[\])], with another format
    default Stream<R> csvStream(byte[] source, CsvFormat format) {
        return CsvRecordReader.stream(callbacks(), source, format);
    }

    /// @param out Output. The writer appends to it
    /// @return Writer
    default CsvWriter<R> csvWriter(StringBuilder out) {
        return csvWriter(out, null);
    }

    /// As [#csvWriter(StringBuilder)], with another format
    default CsvWriter<R> csvWriter(StringBuilder out, CsvFormat format) {
        return CsvRecordWriter.of(objectWriter(), out, format);
    }

    /// @param out Output. Closing the writer flushes to it, and does not close it
    /// @return Writer
    default CsvWriter<R> csvWriter(OutputStream out) {
        return csvWriter(out, null);
    }

    /// As [#csvWriter(OutputStream)], with another format
    default CsvWriter<R> csvWriter(OutputStream out, CsvFormat format) {
        return CsvRecordWriter.of(objectWriter(), out, format);
    }

    /// @param out Output. Closing the writer flushes to it, and does not close it
    /// @return Writer
    default CsvWriter<R> csvWriter(WritableByteChannel out) {
        return csvWriter(out, null);
    }

    /// As [#csvWriter(WritableByteChannel)], with another format
    default CsvWriter<R> csvWriter(WritableByteChannel out, CsvFormat format) {
        return CsvRecordWriter.of(objectWriter(), out, format);
    }

    /// @param path    File. Closing the writer closes it
    /// @param options Options for opening the file. With none, the file is created, or truncated if it exists
    /// @return Writer
    default CsvWriter<R> csvWriter(Path path, OpenOption... options) {
        return csvWriter(path, null, options);
    }

    /// As [#csvWriter(Path, OpenOption...)], with another format
    default CsvWriter<R> csvWriter(Path path, CsvFormat format, OpenOption... options) {
        return CsvRecordWriter.of(objectWriter(), path, format, options);
    }

    /// For a [Collection], the output is sized after the first record: the header and the first row are assumed to
    /// have the same length, and every row to be that long, with some room to spare. This avoids most of the copies
    /// when the builder grows.
    ///
    /// @param records Records
    /// @return CSV with a header row and one row per record. Empty if there are no records
    default String csvString(Iterable<? extends R> records) {
        return csvString(records, null);
    }

    /// As [#csvString(Iterable)], with another format
    default String csvString(Iterable<? extends R> records, CsvFormat format) {
        var out = new StringBuilder(1024);
        try (var writer = csvWriter(out, format)) {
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
}
