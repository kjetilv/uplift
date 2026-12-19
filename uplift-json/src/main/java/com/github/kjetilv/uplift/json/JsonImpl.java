package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.callbacks.DefaultJsonSession;
import com.github.kjetilv.uplift.json.io.JsonWrites;
import com.github.kjetilv.uplift.json.io.Sink;

record JsonImpl(JsonSession jsonSession) implements Json {
    JsonImpl() {
        this(null);
    }

    JsonImpl(JsonSession jsonSession) {
        this.jsonSession = jsonSession == null ? new DefaultJsonSession() : jsonSession;
    }

    @Override
    public String write(Object object) {
        var sb = new StringBuilder();
        try (var string = Sink.string(sb)) {
            JsonWrites.write(string, object);
        }
        return sb.toString();
    }

    @Override
    public void write(Object object, OutputStream outputStream) {
        try (var stream = Sink.stream(outputStream)) {
            JsonWrites.write(stream, object);
        }
    }

    @Override
    public Callbacks parse(Tokens tokens, Callbacks callbacks) {
        return JSON_PULL_PARSER.pull(tokens, callbacks);
    }

    private static final PullParser JSON_PULL_PARSER = new DefaultPullParser();
}
