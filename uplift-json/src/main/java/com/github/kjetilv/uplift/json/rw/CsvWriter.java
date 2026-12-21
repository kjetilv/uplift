package com.github.kjetilv.uplift.json.rw;

import module java.base;

/// Writes records as CSV rows. The first record also gives the header row, with the field names. No records give
/// no output, also no header.
///
/// [#close()] writes buffered output. It closes the output only if the writer opened it, as for a file.
///
/// Not thread-safe.
///
/// @param <R> Type of record
public interface CsvWriter<R extends Record> extends Consumer<R>, AutoCloseable {
    /// Writes one row for each record
    ///
    /// @param records Records
    /// @return This
    default CsvWriter<R> write(Iterable<? extends R> records) {
        records.forEach(this);
        return this;
    }

    /// Writes one row for each record
    ///
    /// @param records Records
    /// @return This
    default CsvWriter<R> write(Stream<? extends R> records) {
        records.forEachOrdered(this);
        return this;
    }

    /// Writes one row. The first call also writes the header row.
    ///
    /// @param record Record
    @Override
    void accept(R record);

    @Override
    void close();
}
