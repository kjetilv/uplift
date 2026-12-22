package com.github.kjetilv.uplift.json.rw;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.ObjectWriter;
import java.util.function.Consumer;
import java.util.function.Function;

public interface RW<R extends Record> {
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
