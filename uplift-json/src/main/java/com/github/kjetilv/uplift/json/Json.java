package com.github.kjetilv.uplift.json;

import module java.base;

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
        try (var stream = Sinks.string(stringBuilder)) {
            stream.write(object);
        }
        return stringBuilder.toString();
    }

    /// Writes the object as UTF-8 bytes, without a [String] in between
    public static byte[] writeBytes(Object object) {
        var out = new ByteArrayOutputStream();
        Io.byteArrays().write(object, out);
        return out.toByteArray();
    }

    public static PullParser pullParser() {
        return new DefaultPullParser();
    }

    private Json() {}

    public static final class Io {
        public static JsonIo<InputStream, OutputStream> streams() {
            return streams(null);
        }

        public static JsonIo<InputStream, OutputStream> streams(JsonSession jsonSession) {
            return jsonSession == null ? IO_STREAMS : new StreamJsonIo(jsonSession);
        }

        public static JsonIo<MemorySegment, MemorySegment> memorySegments() {
            return memorySegments(null, null);
        }

        public static JsonIo<MemorySegment, MemorySegment> memorySegments(JsonSession jsonSession) {
            return memorySegments(jsonSession, null);
        }

        public static JsonIo<MemorySegment, MemorySegment> memorySegments(Charset charset) {
            return memorySegments(null, charset);
        }

        public static JsonIo<MemorySegment, MemorySegment> memorySegments(JsonSession jsonSession, Charset charset) {
            return jsonSession == null && charset == null
                    ? MEMORY_SEGMENTS
                    : new MemorySegmentJsonIo(jsonSession, charset);
        }

        public static JsonIo<ByteBuffer, ByteBuffer> byteBuffers() {
            return byteBuffers(null, null);
        }

        public static JsonIo<ByteBuffer, ByteBuffer> byteBuffers(JsonSession jsonSession) {
            return byteBuffers(jsonSession, null);
        }

        public static JsonIo<ByteBuffer, ByteBuffer> byteBuffers(Charset charset) {
            return byteBuffers(null, charset);
        }

        public static JsonIo<ByteBuffer, ByteBuffer> byteBuffers(JsonSession jsonSession, Charset charset) {
            return jsonSession == null && charset == null ? BYTE_BUFFERS : new ByteBufferJsonIo(jsonSession, charset);
        }

        public static JsonIo<BytesSource, Sink> defaults() {
            return defaults(null);
        }

        public static JsonIo<BytesSource, Sink> defaults(JsonSession jsonSession) {
            return jsonSession == null ? DEFAULT : new BytesSourceJsonIo(jsonSession);
        }

        public static JsonIo<byte[], ByteArrayOutputStream> byteArrays() {
            return byteArrays(null, null);
        }

        public static JsonIo<byte[], ByteArrayOutputStream> byteArrays(JsonSession jsonSession) {
            return byteArrays(jsonSession, null);
        }

        public static JsonIo<byte[], ByteArrayOutputStream> byteArrays(Charset charset) {
            return byteArrays(null, charset);
        }

        public static JsonIo<byte[], ByteArrayOutputStream> byteArrays(JsonSession jsonSession, Charset charset) {
            return jsonSession == null && charset == null ? BYTE_ARRAYS : new ByteArrayJsonIo(jsonSession, charset);
        }

        public static JsonIo<String, StringBuilder> strings() {
            return strings(null);
        }

        public static JsonIo<String, StringBuilder> strings(JsonSession jsonSession) {
            return jsonSession == null ? STRINGS : new StringJsonIo(jsonSession);
        }

        public static JsonIo<char[], CharBuffer> charArrays() {
            return charArrays(null);
        }

        public static JsonIo<char[], CharBuffer> charArrays(JsonSession jsonSession) {
            return jsonSession == null ? CHAR_ARRAYS : new CharJsonIo(jsonSession);
        }

        public static JsonIo<ReadableByteChannel, WritableByteChannel> channels() {
            return channels(null, null);
        }

        public static JsonIo<ReadableByteChannel, WritableByteChannel> channels(JsonSession jsonSession) {
            return channels(jsonSession, null);
        }

        public static JsonIo<ReadableByteChannel, WritableByteChannel> channels(Charset charset) {
            return channels(null, charset);
        }

        public static JsonIo<ReadableByteChannel, WritableByteChannel> channels(
                JsonSession jsonSession, Charset charset) {
            return jsonSession == null && charset == null ? CHANNELS : new ByteChannelJsonIo(jsonSession, charset);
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
