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
    ///
    /// The [CsvFormat] gives the separator, for both read and write. Null means [CsvFormat#DEFAULT].
    public static final class Io {
        public static CsvIo<InputStream, OutputStream> streams() {
            return streams(null);
        }

        public static CsvIo<InputStream, OutputStream> streams(JsonSession jsonSession) {
            return streams(jsonSession, null);
        }

        public static CsvIo<InputStream, OutputStream> streams(JsonSession jsonSession, CsvFormat format) {
            return shared(jsonSession, format) ? STREAMS : new StreamCsvIo(jsonSession, format);
        }

        public static CsvIo<MemorySegment, MemorySegment> memorySegments() {
            return memorySegments(null);
        }

        public static CsvIo<MemorySegment, MemorySegment> memorySegments(JsonSession jsonSession) {
            return memorySegments(jsonSession, null);
        }

        public static CsvIo<MemorySegment, MemorySegment> memorySegments(JsonSession jsonSession, CsvFormat format) {
            return shared(jsonSession, format) ? MEMORY_SEGMENTS : new MemorySegmentCsvIo(jsonSession, format);
        }

        public static CsvIo<ByteBuffer, ByteBuffer> byteBuffers() {
            return byteBuffers(null);
        }

        public static CsvIo<ByteBuffer, ByteBuffer> byteBuffers(JsonSession jsonSession) {
            return byteBuffers(jsonSession, null);
        }

        public static CsvIo<ByteBuffer, ByteBuffer> byteBuffers(JsonSession jsonSession, CsvFormat format) {
            return shared(jsonSession, format) ? BYTE_BUFFERS : new ByteBufferCsvIo(jsonSession, format);
        }

        public static CsvIo<byte[], ByteArrayOutputStream> byteArrays() {
            return byteArrays(null);
        }

        public static CsvIo<byte[], ByteArrayOutputStream> byteArrays(JsonSession jsonSession) {
            return byteArrays(jsonSession, null);
        }

        public static CsvIo<byte[], ByteArrayOutputStream> byteArrays(JsonSession jsonSession, CsvFormat format) {
            return shared(jsonSession, format) ? BYTE_ARRAYS : new ByteArrayCsvIo(jsonSession, format);
        }

        public static CsvIo<String, StringBuilder> strings() {
            return strings(null);
        }

        public static CsvIo<String, StringBuilder> strings(JsonSession jsonSession) {
            return strings(jsonSession, null);
        }

        public static CsvIo<String, StringBuilder> strings(JsonSession jsonSession, CsvFormat format) {
            return shared(jsonSession, format) ? STRINGS : new StringCsvIo(jsonSession, format);
        }

        public static CsvIo<char[], CharBuffer> charArrays() {
            return charArrays(null);
        }

        public static CsvIo<char[], CharBuffer> charArrays(JsonSession jsonSession) {
            return charArrays(jsonSession, null);
        }

        public static CsvIo<char[], CharBuffer> charArrays(JsonSession jsonSession, CsvFormat format) {
            return shared(jsonSession, format) ? CHAR_ARRAYS : new CharCsvIo(jsonSession, format);
        }

        public static CsvIo<ReadableByteChannel, WritableByteChannel> channels() {
            return channels(null);
        }

        public static CsvIo<ReadableByteChannel, WritableByteChannel> channels(JsonSession jsonSession) {
            return channels(jsonSession, null);
        }

        public static CsvIo<ReadableByteChannel, WritableByteChannel> channels(
                JsonSession jsonSession, CsvFormat format) {
            return shared(jsonSession, format) ? CHANNELS : new ByteChannelCsvIo(jsonSession, format);
        }

        public static CsvIo<Path, Path> paths() {
            return paths(null);
        }

        public static CsvIo<Path, Path> paths(JsonSession jsonSession) {
            return paths(jsonSession, null);
        }

        public static CsvIo<Path, Path> paths(JsonSession jsonSession, CsvFormat format) {
            return shared(jsonSession, format) ? PATHS : new PathCsvIo(jsonSession, format);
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

        private static boolean shared(JsonSession jsonSession, CsvFormat format) {
            return jsonSession == null && (format == null || format.separator() == CsvFormat.DEFAULT.separator());
        }
    }
}
