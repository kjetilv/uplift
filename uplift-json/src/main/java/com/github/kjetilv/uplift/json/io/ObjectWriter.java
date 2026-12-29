package com.github.kjetilv.uplift.json.io;

public interface ObjectWriter<T> {
    /// Writes each field with no value, as for a null object, and does not end the object. Used by formats that
    /// write nested values as flat columns, such as CSV, where a null nested value still has its columns.
    ///
    /// @param calls Events
    /// @return Events
    /// @throws UnsupportedOperationException If the object type has fields with more than one value
    default FieldEvents writeNull(FieldEvents calls) {
        throw new UnsupportedOperationException(getClass().getName() + " cannot write a null object as fields");
    }

    FieldEvents write(T object, FieldEvents calls);
}
