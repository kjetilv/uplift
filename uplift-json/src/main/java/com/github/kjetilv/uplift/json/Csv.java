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

        public static CsvIo<InputStream, OutputStream> streams(ReadSession readSession) {
            return streams(readSession, null);
        }

        public static CsvIo<InputStream, OutputStream> streams(ReadSession readSession, CsvFormat format) {
            return shared(readSession, format) ? STREAMS : new StreamCsvIo(readSession, format);
        }

        public static CsvIo<MemorySegment, MemorySegment> memorySegments() {
            return memorySegments(null);
        }

        public static CsvIo<MemorySegment, MemorySegment> memorySegments(ReadSession readSession) {
            return memorySegments(readSession, null);
        }

        public static CsvIo<MemorySegment, MemorySegment> memorySegments(ReadSession readSession, CsvFormat format) {
            return shared(readSession, format) ? MEMORY_SEGMENTS : new MemorySegmentCsvIo(readSession, format);
        }

        public static CsvIo<ByteBuffer, ByteBuffer> byteBuffers() {
            return byteBuffers(null);
        }

        public static CsvIo<ByteBuffer, ByteBuffer> byteBuffers(ReadSession readSession) {
            return byteBuffers(readSession, null);
        }

        public static CsvIo<ByteBuffer, ByteBuffer> byteBuffers(ReadSession readSession, CsvFormat format) {
            return shared(readSession, format) ? BYTE_BUFFERS : new ByteBufferCsvIo(readSession, format);
        }

        public static CsvIo<byte[], ByteArrayOutputStream> byteArrays() {
            return byteArrays(null);
        }

        public static CsvIo<byte[], ByteArrayOutputStream> byteArrays(ReadSession readSession) {
            return byteArrays(readSession, null);
        }

        public static CsvIo<byte[], ByteArrayOutputStream> byteArrays(ReadSession readSession, CsvFormat format) {
            return shared(readSession, format) ? BYTE_ARRAYS : new ByteArrayCsvIo(readSession, format);
        }

        public static CsvIo<String, StringBuilder> strings() {
            return strings(null);
        }

        public static CsvIo<String, StringBuilder> strings(ReadSession readSession) {
            return strings(readSession, null);
        }

        public static CsvIo<String, StringBuilder> strings(ReadSession readSession, CsvFormat format) {
            return shared(readSession, format) ? STRINGS : new StringCsvIo(readSession, format);
        }

        public static CsvIo<char[], CharBuffer> charArrays() {
            return charArrays(null);
        }

        public static CsvIo<char[], CharBuffer> charArrays(ReadSession readSession) {
            return charArrays(readSession, null);
        }

        public static CsvIo<char[], CharBuffer> charArrays(ReadSession readSession, CsvFormat format) {
            return shared(readSession, format) ? CHAR_ARRAYS : new CharCsvIo(readSession, format);
        }

        public static CsvIo<ReadableByteChannel, WritableByteChannel> channels() {
            return channels(null);
        }

        public static CsvIo<ReadableByteChannel, WritableByteChannel> channels(ReadSession readSession) {
            return channels(readSession, null);
        }

        public static CsvIo<ReadableByteChannel, WritableByteChannel> channels(
                ReadSession readSession, CsvFormat format) {
            return shared(readSession, format) ? CHANNELS : new ByteChannelCsvIo(readSession, format);
        }

        public static CsvIo<Path, Path> paths() {
            return paths(null);
        }

        public static CsvIo<Path, Path> paths(ReadSession readSession) {
            return paths(readSession, null);
        }

        public static CsvIo<Path, Path> paths(ReadSession readSession, CsvFormat format) {
            return shared(readSession, format) ? PATHS : new PathCsvIo(readSession, format);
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
        private static final char DEFAULT_SEPARATOR = CsvFormat.DEFAULT.separator();

        private static boolean shared(ReadSession readSession, CsvFormat format) {
            return readSession == null && (format == null || format.separator() == DEFAULT_SEPARATOR);
        }
    }
}
