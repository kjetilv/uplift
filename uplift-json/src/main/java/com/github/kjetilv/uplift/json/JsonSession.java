package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.callbacks.ValueCallbacks;

public interface JsonSession {

    static JsonSession defaultSession() {
        return new DefaultJsonSession();
    }

    Callbacks callbacks(Consumer<Object> onDone);

    final class DefaultJsonSession implements JsonSession {
        @Override
        public Callbacks callbacks(Consumer<Object> onDone) {
            return new ValueCallbacks(onDone);
        }
    }
}
