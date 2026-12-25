package com.github.kjetilv.uplift.kernel;

import module java.base;

public interface Env {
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
