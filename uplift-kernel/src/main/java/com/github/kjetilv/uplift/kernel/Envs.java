package com.github.kjetilv.uplift.kernel;

import module java.base;

public final class Envs {
    public static Env actual() {
        return ENV.updateAndGet(env -> env == null ? new DefaultEnv() : env);
    }

    private Envs() {}

    private static final AtomicReference<Env> ENV = new AtomicReference<>();
}
