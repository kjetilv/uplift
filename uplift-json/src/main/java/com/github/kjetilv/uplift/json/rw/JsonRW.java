package com.github.kjetilv.uplift.json.rw;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.Json;
import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.io.source.ChannelIntSource;
import com.github.kjetilv.uplift.json.rw.json.JsonFromObject;
import com.github.kjetilv.uplift.json.rw.records.BufferedChannelRecordWriter;
import com.github.kjetilv.uplift.json.rw.records.BytesRecordReader;
import com.github.kjetilv.uplift.json.rw.records.BytesRecordWriter;
import com.github.kjetilv.uplift.json.rw.records.ChannelRecordReader;
import com.github.kjetilv.uplift.json.rw.records.ChannelRecordWriter;
import com.github.kjetilv.uplift.json.rw.records.ChunkedChannelWriter;
import com.github.kjetilv.uplift.json.rw.records.InputStreamRecordReader;
import com.github.kjetilv.uplift.json.rw.records.JsonFileStream;
import com.github.kjetilv.uplift.json.rw.records.PathReader;
import com.github.kjetilv.uplift.json.rw.records.PathWriter;
import com.github.kjetilv.uplift.json.rw.records.StringRecordReader;
import com.github.kjetilv.uplift.json.rw.records.StringRecordWriter;

/// Reading and writing of a record type as Json. Generated for records annotated with
/// [`@JsonRecord`][com.github.kjetilv.uplift.json.anno.JsonRecord]. A record that is
/// also
/// annotated with [`@CsvRecord`][com.github.kjetilv.uplift.json.anno.CsvRecord] gets a class that implements both this
/// and [CsvRW].
///
/// @param <R> Type of record
@SuppressWarnings("unused")
public interface JsonRW<R extends Record> extends RW<R> {

    default <K, V> void read(Map<K, V> userMap, Consumer<R> set) {
        new JsonFromObject(callbacks().apply(set)).accept(userMap);
    }

    default RecordReader<String, R> jsonStringReader() {
        return new StringRecordReader<>(callbacks());
    }

    default RecordReader<String, R> jsonStringReader(ReadSession readSession) {
        return new StringRecordReader<>(callbacks(), readSession);
    }

    default RecordReader<ReadableByteChannel, R> jsonChannelReader(int length) {
        return jsonChannelReader((long) length);
    }

    default RecordReader<ReadableByteChannel, R> jsonChannelReader(long length) {
        return new ChannelRecordReader<>(callbacks(), length);
    }

    default RecordReader<ReadableByteChannel, R> jsonChannelReader(ReadSession readSession, int length) {
        return jsonChannelReader(readSession, (long) length);
    }

    default RecordReader<ReadableByteChannel, R> jsonChannelReader(ReadSession readSession, long length) {
        return new ChannelRecordReader<>(callbacks(), readSession, length);
    }

    default RecordReader<InputStream, R> jsonStreamReader() {
        return new InputStreamRecordReader<>(callbacks());
    }

    default RecordReader<InputStream, R> jsonStreamReader(ReadSession readSession) {
        return new InputStreamRecordReader<>(callbacks(), readSession);
    }

    default RecordReader<byte[], R> jsonBytesReader() {
        return new BytesRecordReader<>(callbacks());
    }

    default RecordReader<byte[], R> jsonBytesReader(ReadSession readSession) {
        return new BytesRecordReader<>(callbacks(), readSession);
    }

    default RecordReader<Path, R> jsonFileReader() {
        return new PathReader<>(this::jsonChannelReader);
    }

    // LAZY STREAMS
    //
    // One record per JSON object, from a source with a series of objects, such as JSON Lines. See
    // JsonIo#stream(Object, Function) for the rules, also for values that are not valid.

    /// The stream holds the file open. Close the stream to close the file:
    ///
    /// ```java
    /// try (var users = Users.INSTANCE.jsonStream(path)) {
    ///     users.filter(User::roadWarrior).forEach(this::process);
    /// }
    /// ```
    ///
    /// @param path File
    /// @return Stream of records
    /// @throws UncheckedIOException If the file cannot be opened
    /// @see com.github.kjetilv.uplift.json.JsonIo#stream(Object, Function)
    default Stream<R> jsonStream(Path path) {
        return JsonFileStream.of(callbacks(), path);
    }

    /// @param source Input stream. Closing the returned stream does not close it
    /// @return Stream of records
    /// @see com.github.kjetilv.uplift.json.JsonIo#stream(Object, Function)
    default Stream<R> jsonStream(InputStream source) {
        return Json.Io.streams().stream(source, callbacks());
    }

    /// @param source Channel. Closing the returned stream does not close it
    /// @param length Number of bytes to read. The stream never reads past this
    /// @return Stream of records
    /// @see com.github.kjetilv.uplift.json.JsonIo#stream(Object, Function)
    default Stream<R> jsonStream(ReadableByteChannel source, long length) {
        return Json.Io.defaults().stream(new ChannelIntSource(source, length), callbacks());
    }

    /// @param source UTF-8 bytes, scanned in place. Do not change them while the stream is in use
    /// @return Stream of records
    /// @see com.github.kjetilv.uplift.json.JsonIo#stream(Object, Function)
    default Stream<R> jsonStream(byte[] source) {
        return Json.Io.byteArrays().stream(source, callbacks());
    }

    default RecordWriter<String, R, StringBuilder> jsonStringWriter() {
        return new StringRecordWriter<>(objectWriter());
    }

    default RecordWriter<byte[], R, ByteArrayOutputStream> jsonBytesWriter() {
        return new BytesRecordWriter<R, ByteArrayOutputStream>(objectWriter(), ByteArrayOutputStream::new);
    }

    default RecordWriter<byte[], R, OutputStream> jsonBytesWriter(OutputStream outputStream) {
        return new BytesRecordWriter<>(objectWriter(), outputStream);
    }

    default RecordWriter<Void, R, WritableByteChannel> jsonChannelWriter() {
        return new ChannelRecordWriter<>(objectWriter(), UTF_8);
    }

    default RecordWriter<Void, R, WritableByteChannel> jsonChannelWriter(int bufferSize) {
        return new BufferedChannelRecordWriter<>(objectWriter(), UTF_8, bufferSize);
    }

    default RecordWriter<Void, R, WritableByteChannel> jsonChunkedChannelWriter() {
        return jsonChunkedChannelWriter(null, 0);
    }

    default RecordWriter<Void, R, WritableByteChannel> jsonChunkedChannelWriter(int bufferSize) {
        return jsonChunkedChannelWriter(null, bufferSize);
    }

    default RecordWriter<Void, R, WritableByteChannel> jsonChunkedChannelWriter(Charset charset) {
        return jsonChunkedChannelWriter(charset, 0);
    }

    default RecordWriter<Void, R, WritableByteChannel> jsonChunkedChannelWriter(Charset charset, int bufferSize) {
        return new ChunkedChannelWriter<>(charset, bufferSize, objectWriter());
    }

    default RecordWriter<Path, R, Path> jsonFileWriter() {
        return jsonFileWriter(null, 0);
    }

    default RecordWriter<Path, R, Path> jsonFileWriter(int bufferSize) {
        return jsonFileWriter(null, bufferSize);
    }

    default RecordWriter<Path, R, Path> jsonFileWriter(Path path, OpenOption... openOptions) {
        return jsonFileWriter(path, 0, openOptions);
    }

    default RecordWriter<Path, R, Path> jsonFileWriter(Path path, int bufferSize, OpenOption... openOptions) {
        return new PathWriter<>(jsonChannelWriter(bufferSize), path, openOptions);
    }
}
