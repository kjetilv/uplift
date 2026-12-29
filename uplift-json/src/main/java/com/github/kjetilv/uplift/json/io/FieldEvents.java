package com.github.kjetilv.uplift.json.io;

import module java.base;

import com.github.kjetilv.uplift.json.io.json.JsonWrites;
import com.github.kjetilv.uplift.json.io.sink.JsonStrings;

@SuppressWarnings("unused") // Used from generated code
public interface FieldEvents {
    default FieldEvents stringArray(String field, char[] values) {
        var strings = values == null
                ? null
                : IntStream.range(0, values.length)
                        .mapToObj(i -> String.valueOf(values[i]))
                        .toList();
        return stringArray(field, strings);
    }

    default <T> FieldEvents stringArray(String field, T[] values, Function<T, String> toString) {
        return stringArray(field, values == null ? null : Arrays.asList(values), toString);
    }

    FieldEvents string(String field, String value);

    FieldEvents number(String field, Number value);

    FieldEvents bool(String field, Boolean value);

    FieldEvents numberArray(String field, List<? extends Number> values);

    FieldEvents boolArray(String field, List<Boolean> values);

    FieldEvents numberArray(String field, double[] values);

    FieldEvents numberArray(String field, short[] values);

    FieldEvents numberArray(String field, Number[] values);

    <T> FieldEvents numberArray(String field, T[] values, Function<T, Number> toNumber);

    <T> FieldEvents boolArray(String field, T[] value, Function<T, Boolean> toBool);

    FieldEvents numberArray(String field, long[] values);

    FieldEvents numberArray(String field, int[] values);

    FieldEvents numberArray(String field, float[] values);

    FieldEvents numberArray(String field, byte[] values);

    FieldEvents boolArray(String field, boolean[] value);

    FieldEvents stringArray(String field, String[] values);

    FieldEvents stringArray(String field, List<String> values);

    <R extends Record> FieldEvents objectArray(String field, R[] values, ObjectWriter<R> writer);

    FieldEvents map(String field, Map<?, ?> value, ObjectWriter<Map<?, ?>> writer);

    <R extends Record> FieldEvents object(String field, R value, ObjectWriter<R> writer);

    <R extends Record> FieldEvents objectArray(String field, List<? extends R> values, ObjectWriter<R> writer);

    <T> FieldEvents string(String field, T value, Function<T, String> toString);

    <T> FieldEvents stringArray(String field, List<T> values, Function<T, String> toString);

    <T> FieldEvents number(String field, T value, Function<T, Number> toNumber);

    <T> FieldEvents numberArray(String field, List<? extends T> values, Function<T, Number> toNumber);

    <T> FieldEvents bool(String field, T value, Function<T, Boolean> toBool);

    <T> FieldEvents boolArray(String field, List<? extends T> value, Function<T, Boolean> toBool);

    /// Writes a value of any type that [JsonWrites] supports, such as
    /// lists, maps and optionals. Values that
    /// [count as null][JsonStrings#writesNull(Object)] are left out, as
    /// nulls are by the other methods.
    ///
    /// @param field Field name
    /// @param value Value, may be null
    /// @return This
    FieldEvents value(String field, Object value);

    void done();
}
