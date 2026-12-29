package com.github.kjetilv.uplift.json.io;

import module java.base;

import com.github.kjetilv.uplift.json.io.sink.AbstractSink;

/// Output for JSON and CSV text. Get an instance from [Sinks].
public sealed interface Sink extends AutoCloseable permits AbstractSink {

    /// Writes the object as JSON
    ///
    /// @param object Object
    /// @return This
    Sink write(Object object);

    /// Writes the string form of the object
    ///
    /// @param obj Object
    void accept(Object obj);

    void accept(boolean bool);

    /// Writes a number. This is the only place numbers are formatted:
    ///
    /// * Integral boxed types go to [#accept(long)], which sinks may write without allocating
    /// * Doubles and floats go to [#accept(double)] and [#accept(float)], which reject NaN and infinity
    /// * Other numbers, such as [BigDecimal] and [BigInteger], are written by their `toString`. For
    ///   [BigDecimal], this uses exponent notation for large and small exponents, so the output stays
    ///   proportional to the number of digits. [BigDecimal#toPlainString()] would write `1e1000000` as a
    ///   million characters.
    ///
    /// @param number Number
    /// @throws IllegalArgumentException If the number is NaN or infinite
    void accept(Number number);

    /// @param value Value, written in decimal
    void accept(long value);

    /// @param value Value, written as [Double#toString(double)] does
    /// @throws IllegalArgumentException If the value is NaN or infinite, which JSON cannot represent
    void accept(double value);

    /// @param value Value, written as [Float#toString(float)] does
    /// @throws IllegalArgumentException If the value is NaN or infinite, which JSON cannot represent
    void accept(float value);

    /// @param c A character
    void accept(char c);

    void accept(String string);

    /// @return Mark that tells if anything was written after this call
    Mark mark();

    /// Writes the string as JSON string content, escaped, without quotes.
    ///
    /// @param string String
    void acceptEscaped(String string);

    /// Writes the string as a JSON string, escaped and quoted.
    ///
    /// @param string String
    void acceptQuoted(String string);

    /// Writes the field name of an object member: escaped and quoted, followed by a colon.
    ///
    /// @param field Field name
    void acceptField(String field);

    /// Writes a CSV cell, see RFC 4180. The cell is quoted if it contains the separator, `"`, `\r` or `\n`, and a quote
    /// in it
    /// is doubled. An empty string is written as `""`, so that it is not read as null.
    ///
    /// @param value     Cell value, not null
    /// @param separator Character between cells. This method does not write it
    void acceptCsv(String value, char separator);

    long length();

    /// Declared without `throws`, so that try-with-resources needs no catch
    @Override
    void close();

    @FunctionalInterface
    interface Mark {
        boolean moved();
    }
}
