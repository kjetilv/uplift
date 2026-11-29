package com.github.kjetilv.uplift.json.io;

import module java.base;

/// Field names in their written form: escaped, quoted and followed by a colon.
///
/// Generated writers pass the same string constant for a field on every write. The written form is
/// therefore kept in a small cache, which is found by the identity of the string. The cache is shared
/// between threads: its slots hold immutable entries, and a lost update only costs a new encoding. Long
/// names are not kept, so that dynamic names, such as map keys, cannot hold on to much memory.
///
/// @param <T> Written form, such as a string or UTF-8 bytes. Callers must not change it.
final class EncodedFields<T> {

    private final Function<String, T> encoder;

    private final Entry<T>[] entries;

    /// @param encoder Creates the written form from the [escaped, quoted name and colon][#written(String)]
    @SuppressWarnings("unchecked")
    EncodedFields(Function<String, T> encoder) {
        this.encoder = Objects.requireNonNull(encoder, "encoder");
        this.entries = (Entry<T>[]) new Entry<?>[SIZE];
    }

    /// @param field Field name
    /// @return Written form of the field name
    T get(String field) {
        var slot = System.identityHashCode(field) & MASK;
        var entry = entries[slot];
        if (entry != null && entry.field() == field) {
            return entry.encoded();
        }
        var encoded = encoder.apply(written(field));
        if (field.length() <= MAX_CACHED_LENGTH) {
            entries[slot] = new Entry<>(field, encoded);
        }
        return encoded;
    }

    /// Field names as UTF-8 bytes, shared by the sinks that write bytes
    static final EncodedFields<byte[]> UTF_8_BYTES =
        new EncodedFields<>(written -> written.getBytes(StandardCharsets.UTF_8));

    /// @param field Field name
    /// @return The field name escaped and quoted, followed by a colon
    static String written(String field) {
        return "\"" + JsonStrings.escape(field) + "\":";
    }

    private static final int SIZE = 1024;

    private static final int MASK = SIZE - 1;

    private static final int MAX_CACHED_LENGTH = 64;

    /// A field name, and its written form
    private record Entry<T>(String field, T encoded) {
    }
}
