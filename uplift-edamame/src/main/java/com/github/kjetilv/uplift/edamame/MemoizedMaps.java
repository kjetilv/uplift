package com.github.kjetilv.uplift.edamame;

import module java.base;

/// Read-only access to [memoized maps][MapsMemoizers].
///
/// @param <I> Id type, used to identify maps
/// @param <K> Key type, used as keys in stored maps
public interface MemoizedMaps<I, K> extends Function<I, Map<K, ?>> {

    @Override
    default Map<K, ?> apply(I i) {
        return get(i);
    }

    /// @return The number of maps memoized
    int size();

    /// @param id Id
    /// @return Stored map, or null of the identifier was unknown
    Map<K, ?> get(I id);
}
