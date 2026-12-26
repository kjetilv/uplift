package com.github.kjetilv.uplift.json.rw;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.ObjectWriter;
import com.github.kjetilv.uplift.json.rw.json.FromMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;

public interface RW<R extends Record> {

    default <K, V> R read(Map<K, V> userMap) {
        var ref = new AtomicReference<R>();
        read(userMap, ref::set);
        return ref.get();
    }

    default <K, V> void read(Map<K, V> userMap, Consumer<R> set) {
        new FromMap(callbacks().apply(set)).accept(userMap);
    }
    /// @param onDone Gets the record when it is complete
    /// @return Callbacks that build one record
    default Callbacks callbacks(Consumer<R> onDone) {
        return callbacks().apply(onDone);
    }

    /// @return Factory for callbacks that build one record, and give it to the consumer
    Function<Consumer<R>, Callbacks> callbacks();

    /// @return Writer that gives the fields of one record as events
    ObjectWriter<R> objectWriter();
}
