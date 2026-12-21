package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.io.ByteArrayJsonIo;
import com.github.kjetilv.uplift.json.io.ByteBufferJsonIo;
import com.github.kjetilv.uplift.json.io.ByteChannelJsonIo;
import com.github.kjetilv.uplift.json.io.BytesSourceJsonIo;
import com.github.kjetilv.uplift.json.io.CharJsonIo;
import com.github.kjetilv.uplift.json.io.MemorySegmentJsonIo;
import com.github.kjetilv.uplift.json.io.StreamJsonIo;
import com.github.kjetilv.uplift.json.io.StringJsonIo;

@SuppressWarnings({"unused", "UnusedReturnValue"})
public final class Json {

    public static String write(Object object) {
        var stringBuilder = new StringBuilder();
        try (var stream = Sink.string(stringBuilder)) {
            stream.write(object);
        }
        return stringBuilder.toString();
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
            return memorySegments(null);
        }

        public static JsonIo<MemorySegment, MemorySegment> memorySegments(JsonSession jsonSession) {
            return jsonSession == null ? MEMORY_SEGMENTS : new MemorySegmentJsonIo(jsonSession);
        }

        public static JsonIo<ByteBuffer, ByteBuffer> byteBuffers() {
            return byteBuffers(null);
        }

        public static JsonIo<ByteBuffer, ByteBuffer> byteBuffers(JsonSession jsonSession) {
            return jsonSession == null ? BYTE_BUFFERS : new ByteBufferJsonIo(jsonSession);
        }

        public static JsonIo<BytesSource, Sink> defaults() {
            return defaults(null);
        }

        public static JsonIo<BytesSource, Sink> defaults(JsonSession jsonSession) {
            return jsonSession == null ? DEFAULT : new BytesSourceJsonIo(jsonSession);
        }

        public static JsonIo<byte[], byte[]> byteArrays() {
            return byteArrays(null);
        }

        public static JsonIo<byte[], byte[]> byteArrays(JsonSession jsonSession) {
            return jsonSession == null ? BYTE_ARRAYS : new ByteArrayJsonIo(jsonSession);
        }

        public static JsonIo<String, StringBuilder> strings() {
            return strings(null);
        }

        public static JsonIo<String, StringBuilder> strings(JsonSession jsonSession) {
            return jsonSession == null ? STRINGS : new StringJsonIo(jsonSession);
        }

        public static JsonIo<char[], char[]> charArrays() {
            return charArrays(null);
        }

        public static JsonIo<char[], char[]> charArrays(JsonSession jsonSession) {
            return jsonSession == null ? CHAR_ARRAYS : new CharJsonIo(jsonSession);
        }

        public static JsonIo<ReadableByteChannel, WritableByteChannel> channels(JsonSession jsonSession) {
            return channels(jsonSession, null);
        }

        public static JsonIo<ReadableByteChannel, WritableByteChannel> channels(Charset charset) {
            return channels(null, charset);
        }

        public static JsonIo<ReadableByteChannel, WritableByteChannel> channels(
                JsonSession jsonSession, Charset charset) {
            return jsonSession == null ? CHANNELS : new ByteChannelJsonIo(jsonSession, charset);
        }

        private Io() {}

        private static final JsonIo<char[], char[]> CHAR_ARRAYS = new CharJsonIo();
        private static final JsonIo<BytesSource, Sink> DEFAULT = new BytesSourceJsonIo();
        private static final JsonIo<String, StringBuilder> STRINGS = new StringJsonIo();
        private static final JsonIo<ReadableByteChannel, WritableByteChannel> CHANNELS = new ByteChannelJsonIo();
        private static final JsonIo<byte[], byte[]> BYTE_ARRAYS = new ByteArrayJsonIo();
        private static final JsonIo<ByteBuffer, ByteBuffer> BYTE_BUFFERS = new ByteBufferJsonIo();
        private static final JsonIo<MemorySegment, MemorySegment> MEMORY_SEGMENTS = new MemorySegmentJsonIo();
        private static final JsonIo<InputStream, OutputStream> IO_STREAMS = new StreamJsonIo();
    }
}
