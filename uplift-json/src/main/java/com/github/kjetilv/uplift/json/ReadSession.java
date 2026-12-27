package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.callbacks.ValueCallbacks;

/// A read session which may hold data between parses.  [By default][#createDefault()], the
/// session is stateless.
@FunctionalInterface
public interface ReadSession {

    static ReadSession createDefault() {
        return ValueCallbacks::new;
    }

    /// Create a callbacks in this session
    ///
    /// @param onDone Invoked with a completed object
    Callbacks callbacks(Consumer<Object> onDone);
}
