package com.github.kjetilv.uplift.json;

import module java.base;

/// Writes records as CSV rows. The first record also gives the header row, with the field names. No records give
/// no output, also no header.
///
/// [#close()] writes buffered output. It closes the output only if the writer opened it, as for a file.
///
/// Not thread-safe.
///
/// @param <T> Type of record
public interface CsvWriter<T extends Record> extends Consumer<T>, AutoCloseable {

    /// Writes one row. The first call also writes the header row.
    ///
    /// @param record Record
    @Override
    void accept(T record);

    /// Writes one row for each record
    ///
    /// @param records Records
    /// @return This
    default CsvWriter<T> write(Iterable<? extends T> records) {
        records.forEach(this);
        return this;
    }

    /// Writes one row for each record
    ///
    /// @param records Records
    /// @return This
    default CsvWriter<T> write(Stream<? extends T> records) {
        records.forEachOrdered(this);
        return this;
    }

    @Override
    void close();
}
