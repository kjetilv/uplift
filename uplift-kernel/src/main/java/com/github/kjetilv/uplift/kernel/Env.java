package com.github.kjetilv.uplift.kernel;

import module java.base;

import com.github.kjetilv.uplift.kernel.aws.DefaultEnv;

public interface Env {

    AtomicReference<DefaultEnv> ENV = new AtomicReference<>();

    static Env actual() {
        return ENV.updateAndGet(env -> env == null ? new DefaultEnv() : env);
    }

    default String accessKey() {
        return accessKey(null);
    }

    default String secretKey() {
        return secretKey(null);
    }

    URI awsLambdaUri();

    String awsLambdaRuntimeApi();

    String accessKey(String profile);

    String secretKey(String profile);

    String sessionToken();
}
