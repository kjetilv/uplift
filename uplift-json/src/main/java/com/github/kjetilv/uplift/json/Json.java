package com.github.kjetilv.uplift.json;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.io.JsonWrites;
import com.github.kjetilv.uplift.json.io.Sink;

@SuppressWarnings({"unused", "UnusedReturnValue"})
public interface Json {

    static String write(Object object) {
        try (var baos = new ByteArrayOutputStream()) {
            try (var stream = Sink.stream(baos)) {
                JsonWrites.write(stream, object);
            }
            return baos.toString(UTF_8);
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to write " + object, e);
        }
    }

    static PullParser pullParser() {
        return new DefaultPullParser();
    }
}
