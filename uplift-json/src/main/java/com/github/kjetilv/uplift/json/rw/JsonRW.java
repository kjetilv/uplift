package com.github.kjetilv.uplift.json.rw;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.records.BufferedChannelRecordWriter;
import com.github.kjetilv.uplift.json.records.BytesRecordReader;
import com.github.kjetilv.uplift.json.records.BytesRecordWriter;
import com.github.kjetilv.uplift.json.records.ChannelRecordReader;
import com.github.kjetilv.uplift.json.records.ChannelRecordWriter;
import com.github.kjetilv.uplift.json.records.InputStreamRecordReader;
import com.github.kjetilv.uplift.json.records.PathReader;
import com.github.kjetilv.uplift.json.records.PathWriter;
import com.github.kjetilv.uplift.json.records.RecordReader;
import com.github.kjetilv.uplift.json.records.RecordWriter;
import com.github.kjetilv.uplift.json.records.StringRecordReader;
import com.github.kjetilv.uplift.json.records.StringRecordWriter;
import com.github.kjetilv.uplift.json.rw.json.ChunkedChannelWriter;
import com.github.kjetilv.uplift.json.rw.json.FromMap;

/// Reading and writing of a record type as Json. Generated for records annotated with
/// [`@JsonRecord`][com.github.kjetilv.uplift.json.anno.JsonRecord]. A record that is
/// also
/// annotated with [`@CsvRecord`][com.github.kjetilv.uplift.json.anno.CsvRecord] gets a class that implements both this
/// and [CsvRW].
///
/// @param <R> Type of record
@SuppressWarnings("unused")
public interface JsonRW<R extends Record> extends RW<R> {

    // READERS

    default <K, V> R read(Map<K, V> userMap, Class<R> type) {
        var ref = new AtomicReference<R>();
        read(userMap, ref::set);
        return ref.get();
    }

    default <K, V> void read(Map<K, V> userMap, Consumer<R> set) {
        new FromMap(callbacks().apply(set)).accept(userMap);
    }

    default RecordReader<String, R> jsonStringReader() {
        return new StringRecordReader<>(callbacks());
    }

    default RecordReader<String, R> jsonStringReader(JsonSession jsonSession) {
        return new StringRecordReader<>(callbacks(), jsonSession);
    }

    default RecordReader<ReadableByteChannel, R> jsonChannelReader(int length) {
        return jsonChannelReader((long) length);
    }

    default RecordReader<ReadableByteChannel, R> jsonChannelReader(long length) {
        return new ChannelRecordReader<>(callbacks(), length);
    }

    default RecordReader<ReadableByteChannel, R> jsonChannelReader(JsonSession jsonSession, int length) {
        return jsonChannelReader(jsonSession, (long) length);
    }

    default RecordReader<ReadableByteChannel, R> jsonChannelReader(JsonSession jsonSession, long length) {
        return new ChannelRecordReader<>(callbacks(), jsonSession, length);
    }

    default RecordReader<InputStream, R> jsonStreamReader() {
        return new InputStreamRecordReader<>(callbacks());
    }

    default RecordReader<InputStream, R> jsonStreamReader(JsonSession jsonSession) {
        return new InputStreamRecordReader<>(callbacks(), jsonSession);
    }

    default RecordReader<byte[], R> jsonBytesReader() {
        return new BytesRecordReader<>(callbacks());
    }

    default RecordReader<byte[], R> jsonBytesReader(JsonSession jsonSession) {
        return new BytesRecordReader<>(callbacks(), jsonSession);
    }

    default RecordReader<Path, R> jsonFileReader() {
        return new PathReader<>(this::jsonChannelReader);
    }

    // WRITERS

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
