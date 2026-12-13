package com.github.kjetilv.uplift.json.rw;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.JsonReader;
import com.github.kjetilv.uplift.json.events.CsvReader;

/// Reading of a record type from CSV. Generated for records annotated with `@CsvRecord`. A record that is also
/// annotated with `@JsonRecord` gets a class that implements both this and [JsonRW].
///
/// The readers read CSV with a header row, see [com.github.kjetilv.uplift.json.bytes.CsvTokens]. With
/// `read(source, consumer)`, the consumer gets one record per data row. `read(source)` is for input with at most
/// one data row.
///
/// @param <T> Type of record
public interface CsvRW<T extends Record> {

    default JsonReader<String, T> csvReader() {
        return CsvReader.ofString(callbacks());
    }

    default JsonReader<byte[], T> csvBytesReader() {
        return CsvReader.ofBytes(callbacks());
    }

    /// @return Reader for a stream. The reader does not close the stream
    default JsonReader<InputStream, T> csvStreamReader() {
        return CsvReader.ofStream(callbacks());
    }

    /// @param length Number of bytes to read. The reader never reads past this
    /// @return Reader for a channel. The reader does not close the channel
    default JsonReader<ReadableByteChannel, T> csvChannelReader(long length) {
        return CsvReader.ofChannel(callbacks(), length);
    }

    /// @return Reader for a file. The reader opens and closes the file
    default JsonReader<Path, T> csvFileReader() {
        return CsvReader.ofFile(callbacks());
    }

    // Implementor responsibilities

    /// @return Factory for callbacks that build one record, and give it to the consumer
    Function<Consumer<T>, Callbacks> callbacks();
}
