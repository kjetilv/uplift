package com.github.kjetilv.uplift.json.runtime;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;

record NullCallbacks(Callbacks parent) implements Callbacks {
    @Override
    public Callbacks objectEnded() {
        return parent;
    }
}
