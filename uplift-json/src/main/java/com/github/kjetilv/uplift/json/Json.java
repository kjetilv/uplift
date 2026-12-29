package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.io.Sinks;
import com.github.kjetilv.uplift.json.io.json.ByteArrayJsonIo;
import com.github.kjetilv.uplift.json.io.json.ByteBufferJsonIo;
import com.github.kjetilv.uplift.json.io.json.ByteChannelJsonIo;
import com.github.kjetilv.uplift.json.io.json.BytesSourceJsonIo;
import com.github.kjetilv.uplift.json.io.json.CharJsonIo;
import com.github.kjetilv.uplift.json.io.json.MemorySegmentJsonIo;
import com.github.kjetilv.uplift.json.io.json.StreamJsonIo;
import com.github.kjetilv.uplift.json.io.json.StringJsonIo;

@SuppressWarnings({"unused", "UnusedReturnValue"})
public final class Json {

    public static String write(Object object) {
        var stringBuilder = new StringBuilder();
        try (var stringSink = Sinks.string(stringBuilder)) {
            stringSink.write(object);
        }
        return stringBuilder.toString();
    }

    /// Writes the object as UTF-8 bytes, without a [String] in between
    public static byte[] writeBytes(Object object) {
        var out = new ByteArrayOutputStream();
        var streamSink = Sinks.stream(out, StandardCharsets.UTF_8);
        try (out;
                streamSink) {
            streamSink.write(object);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to write " + object, e);
        }
        return out.toByteArray();
    }

    private Json() {}

    public static final class Io {
        public static JsonIo<InputStream, OutputStream> streams() {
            return streams(null);
        }

        public static JsonIo<InputStream, OutputStream> streams(ReadSession readSession) {
            return readSession == null ? IO_STREAMS : new StreamJsonIo(readSession);
        }

        public static JsonIo<MemorySegment, MemorySegment> memorySegments() {
            return memorySegments(null, null);
        }

        public static JsonIo<MemorySegment, MemorySegment> memorySegments(ReadSession readSession) {
            return memorySegments(readSession, null);
        }

        public static JsonIo<MemorySegment, MemorySegment> memorySegments(Charset charset) {
            return memorySegments(null, charset);
        }

        public static JsonIo<MemorySegment, MemorySegment> memorySegments(ReadSession readSession, Charset charset) {
            return readSession == null && charset == null
                    ? MEMORY_SEGMENTS
                    : new MemorySegmentJsonIo(readSession, charset);
        }

        public static JsonIo<ByteBuffer, ByteBuffer> byteBuffers() {
            return byteBuffers(null, null);
        }

        public static JsonIo<ByteBuffer, ByteBuffer> byteBuffers(ReadSession readSession) {
            return byteBuffers(readSession, null);
        }

        public static JsonIo<ByteBuffer, ByteBuffer> byteBuffers(Charset charset) {
            return byteBuffers(null, charset);
        }

        public static JsonIo<ByteBuffer, ByteBuffer> byteBuffers(ReadSession readSession, Charset charset) {
            return readSession == null && charset == null ? BYTE_BUFFERS : new ByteBufferJsonIo(readSession, charset);
        }

        public static JsonIo<BytesSource, Sink> defaults() {
            return defaults(null);
        }

        public static JsonIo<BytesSource, Sink> defaults(ReadSession readSession) {
            return readSession == null ? DEFAULT : new BytesSourceJsonIo(readSession);
        }

        public static JsonIo<byte[], ByteArrayOutputStream> byteArrays() {
            return byteArrays(null, null);
        }

        public static JsonIo<byte[], ByteArrayOutputStream> byteArrays(ReadSession readSession) {
            return byteArrays(readSession, null);
        }

        public static JsonIo<byte[], ByteArrayOutputStream> byteArrays(Charset charset) {
            return byteArrays(null, charset);
        }

        public static JsonIo<byte[], ByteArrayOutputStream> byteArrays(ReadSession readSession, Charset charset) {
            return readSession == null && charset == null ? BYTE_ARRAYS : new ByteArrayJsonIo(readSession, charset);
        }

        public static JsonIo<String, StringBuilder> strings() {
            return strings(null);
        }

        public static JsonIo<String, StringBuilder> strings(ReadSession readSession) {
            return readSession == null ? STRINGS : new StringJsonIo(readSession);
        }

        public static JsonIo<char[], CharBuffer> charArrays() {
            return charArrays(null);
        }

        public static JsonIo<char[], CharBuffer> charArrays(ReadSession readSession) {
            return readSession == null ? CHAR_ARRAYS : new CharJsonIo(readSession);
        }

        public static JsonIo<ReadableByteChannel, WritableByteChannel> channels() {
            return channels(null, null);
        }

        public static JsonIo<ReadableByteChannel, WritableByteChannel> channels(ReadSession readSession) {
            return channels(readSession, null);
        }

        public static JsonIo<ReadableByteChannel, WritableByteChannel> channels(Charset charset) {
            return channels(null, charset);
        }

        public static JsonIo<ReadableByteChannel, WritableByteChannel> channels(
                ReadSession readSession, Charset charset) {
            return readSession == null && charset == null ? CHANNELS : new ByteChannelJsonIo(readSession, charset);
        }

        private Io() {}

        private static final JsonIo<char[], CharBuffer> CHAR_ARRAYS = new CharJsonIo();
        private static final JsonIo<BytesSource, Sink> DEFAULT = new BytesSourceJsonIo();
        private static final JsonIo<String, StringBuilder> STRINGS = new StringJsonIo();
        private static final JsonIo<ReadableByteChannel, WritableByteChannel> CHANNELS = new ByteChannelJsonIo();
        private static final JsonIo<byte[], ByteArrayOutputStream> BYTE_ARRAYS = new ByteArrayJsonIo();
        private static final JsonIo<ByteBuffer, ByteBuffer> BYTE_BUFFERS = new ByteBufferJsonIo();
        private static final JsonIo<MemorySegment, MemorySegment> MEMORY_SEGMENTS = new MemorySegmentJsonIo();
        private static final JsonIo<InputStream, OutputStream> IO_STREAMS = new StreamJsonIo();
    }
}
