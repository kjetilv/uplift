package com.github.kjetilv.uplift.lambda;

import module java.base;

interface Headered {
    default Optional<String> header(String name) {
        var value = headers().get(name);
        if (value == null) {
            return headers().entrySet().stream()
                    .filter(entry -> entry.getKey().equalsIgnoreCase(name))
                    .findFirst()
                    .map(Map.Entry::getValue)
                    .map(Object::toString);
        }
        return Optional.of(value.toString());
    }

    Map<String, Object> headers();
}
