package com.github.kjetilv.uplift.json.rw;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.ObjectWriter;
import com.github.kjetilv.uplift.json.events.BufferedChannelJsonWriter;
import com.github.kjetilv.uplift.json.events.BytesJsonReader;
import com.github.kjetilv.uplift.json.events.BytesJsonWriter;
import com.github.kjetilv.uplift.json.events.ChannelJsonReader;
import com.github.kjetilv.uplift.json.events.ChannelJsonWriter;
import com.github.kjetilv.uplift.json.events.InputStreamJsonReader;
import com.github.kjetilv.uplift.json.events.StringJsonReader;
import com.github.kjetilv.uplift.json.events.StringJsonWriter;

@SuppressWarnings("unused")
public interface JsonRW<R extends Record> {

    // READERS

    default <K, V> R read(Map<K, V> userMap, Class<R> type) {
        var ref = new AtomicReference<R>();
        read(userMap, ref::set);
        return ref.get();
    }

    default <K, V> void read(Map<K, V> userMap, Consumer<R> set) {
        new FromMap(callbacks().apply(set)).accept(userMap);
    }

    default JsonReader<String, R> stringReader() {
        return new StringJsonReader<>(callbacks());
    }

    default JsonReader<String, R> stringReader(JsonSession jsonSession) {
        return new StringJsonReader<>(callbacks(), jsonSession);
    }

    default JsonReader<ReadableByteChannel, R> channelReader(int length) {
        return channelReader((long) length);
    }

    default JsonReader<ReadableByteChannel, R> channelReader(long length) {
        return new ChannelJsonReader<>(callbacks(), length);
    }

    default JsonReader<ReadableByteChannel, R> channelReader(JsonSession jsonSession, int length) {
        return channelReader(jsonSession, (long) length);
    }

    default JsonReader<ReadableByteChannel, R> channelReader(JsonSession jsonSession, long length) {
        return new ChannelJsonReader<>(callbacks(), jsonSession, length);
    }

    default JsonReader<InputStream, R> streamReader() {
        return new InputStreamJsonReader<>(callbacks());
    }

    default JsonReader<InputStream, R> streamReader(JsonSession jsonSession) {
        return new InputStreamJsonReader<>(callbacks(), jsonSession);
    }

    default JsonReader<byte[], R> bytesReader() {
        return new BytesJsonReader<>(callbacks());
    }

    default JsonReader<byte[], R> bytesReader(JsonSession jsonSession) {
        return new BytesJsonReader<>(callbacks(), jsonSession);
    }

    default JsonReader<Path, R> fileReader() {
        return new PathReader<>(this::channelReader);
    }

    // WRITERS

    default JsonWriter<String, R, StringBuilder> stringWriter() {
        return new StringJsonWriter<>(objectWriter());
    }

    default JsonWriter<byte[], R, ByteArrayOutputStream> bytesWriter() {
        return new BytesJsonWriter<R, ByteArrayOutputStream>(objectWriter(), ByteArrayOutputStream::new);
    }

    default JsonWriter<byte[], R, OutputStream> bytesWriter(OutputStream outputStream) {
        return new BytesJsonWriter<>(objectWriter(), outputStream);
    }

    default JsonWriter<Void, R, WritableByteChannel> channelWriter() {
        return new ChannelJsonWriter<>(objectWriter(), UTF_8);
    }

    default JsonWriter<Void, R, WritableByteChannel> channelWriter(int bufferSize) {
        return new BufferedChannelJsonWriter<>(objectWriter(), UTF_8, bufferSize);
    }

    default JsonWriter<Void, R, WritableByteChannel> chunkedChannelWriter() {
        return chunkedChannelWriter(null, 0);
    }

    default JsonWriter<Void, R, WritableByteChannel> chunkedChannelWriter(int bufferSize) {
        return chunkedChannelWriter(null, bufferSize);
    }

    default JsonWriter<Void, R, WritableByteChannel> chunkedChannelWriter(Charset charset) {
        return chunkedChannelWriter(charset, 0);
    }

    default JsonWriter<Void, R, WritableByteChannel> chunkedChannelWriter(Charset charset, int bufferSize) {
        return new ChunkedChannelWriter<>(charset, bufferSize, objectWriter());
    }

    default JsonWriter<Path, R, Path> fileWriter() {
        return fileWriter(null, 0);
    }

    default JsonWriter<Path, R, Path> fileWriter(int bufferSize) {
        return fileWriter(null, bufferSize);
    }

    default JsonWriter<Path, R, Path> fileWriter(Path path, OpenOption... openOptions) {
        return fileWriter(path, 0, openOptions);
    }

    default JsonWriter<Path, R, Path> fileWriter(Path path, int bufferSize, OpenOption... openOptions) {
        return new PathWriter<>(channelWriter(bufferSize), path, openOptions);
    }

    // Implementor responsibilities

    Callbacks callbacks(Consumer<R> onDone);

    Function<Consumer<R>, Callbacks> callbacks();

    ObjectWriter<R> objectWriter();
}
