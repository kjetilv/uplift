package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.io.csv.ByteArrayCsvIo;
import com.github.kjetilv.uplift.json.io.csv.ByteBufferCsvIo;
import com.github.kjetilv.uplift.json.io.csv.ByteChannelCsvIo;
import com.github.kjetilv.uplift.json.io.csv.CharCsvIo;
import com.github.kjetilv.uplift.json.io.csv.MemorySegmentCsvIo;
import com.github.kjetilv.uplift.json.io.csv.PathCsvIo;
import com.github.kjetilv.uplift.json.io.csv.StreamCsvIo;
import com.github.kjetilv.uplift.json.io.csv.StringCsvIo;

/// Reads CSV with the same [Callbacks] as [Json], and writes plain values as CSV. [Io] gives a [CsvIo] for each pair
/// of input and output types, see [CsvIo] for the methods.
public final class Csv {

    private Csv() {}

    /// Each method gives a [CsvIo] for one input type. The session builds the values for `list`, `lists` and `maps`,
    /// for example a session that shares equal values between reads. Null means the default session, and gives a
    /// shared instance.
    public static final class Io {
        public static CsvIo<InputStream, OutputStream> streams() {
            return streams(null);
        }

        public static CsvIo<InputStream, OutputStream> streams(JsonSession jsonSession) {
            return jsonSession == null ? STREAMS : new StreamCsvIo(jsonSession);
        }

        public static CsvIo<MemorySegment, MemorySegment> memorySegments() {
            return memorySegments(null);
        }

        public static CsvIo<MemorySegment, MemorySegment> memorySegments(JsonSession jsonSession) {
            return jsonSession == null ? MEMORY_SEGMENTS : new MemorySegmentCsvIo(jsonSession);
        }

        public static CsvIo<ByteBuffer, ByteBuffer> byteBuffers() {
            return byteBuffers(null);
        }

        public static CsvIo<ByteBuffer, ByteBuffer> byteBuffers(JsonSession jsonSession) {
            return jsonSession == null ? BYTE_BUFFERS : new ByteBufferCsvIo(jsonSession);
        }

        public static CsvIo<byte[], ByteArrayOutputStream> byteArrays() {
            return byteArrays(null);
        }

        public static CsvIo<byte[], ByteArrayOutputStream> byteArrays(JsonSession jsonSession) {
            return jsonSession == null ? BYTE_ARRAYS : new ByteArrayCsvIo(jsonSession);
        }

        public static CsvIo<String, StringBuilder> strings() {
            return strings(null);
        }

        public static CsvIo<String, StringBuilder> strings(JsonSession jsonSession) {
            return jsonSession == null ? STRINGS : new StringCsvIo(jsonSession);
        }

        public static CsvIo<char[], CharBuffer> charArrays() {
            return charArrays(null);
        }

        public static CsvIo<char[], CharBuffer> charArrays(JsonSession jsonSession) {
            return jsonSession == null ? CHAR_ARRAYS : new CharCsvIo(jsonSession);
        }

        public static CsvIo<ReadableByteChannel, WritableByteChannel> channels() {
            return channels(null);
        }

        public static CsvIo<ReadableByteChannel, WritableByteChannel> channels(JsonSession jsonSession) {
            return jsonSession == null ? CHANNELS : new ByteChannelCsvIo(jsonSession);
        }

        public static CsvIo<Path, Path> paths() {
            return paths(null);
        }

        public static CsvIo<Path, Path> paths(JsonSession jsonSession) {
            return jsonSession == null ? PATHS : new PathCsvIo(jsonSession);
        }

        private Io() {}

        private static final CsvIo<InputStream, OutputStream> STREAMS = new StreamCsvIo();
        private static final CsvIo<MemorySegment, MemorySegment> MEMORY_SEGMENTS = new MemorySegmentCsvIo();
        private static final CsvIo<ByteBuffer, ByteBuffer> BYTE_BUFFERS = new ByteBufferCsvIo();
        private static final CsvIo<byte[], ByteArrayOutputStream> BYTE_ARRAYS = new ByteArrayCsvIo();
        private static final CsvIo<String, StringBuilder> STRINGS = new StringCsvIo();
        private static final CsvIo<char[], CharBuffer> CHAR_ARRAYS = new CharCsvIo();
        private static final CsvIo<ReadableByteChannel, WritableByteChannel> CHANNELS = new ByteChannelCsvIo();
        private static final CsvIo<Path, Path> PATHS = new PathCsvIo();
    }
}
