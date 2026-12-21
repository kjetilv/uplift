package com.github.kjetilv.uplift.json.io;

import module java.base;

import com.github.kjetilv.uplift.json.BytesSource;
import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.DefaultPullParser;
import com.github.kjetilv.uplift.json.JsonIo;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.PullParser;
import com.github.kjetilv.uplift.json.ReadException;
import com.github.kjetilv.uplift.json.Sink;
import com.github.kjetilv.uplift.json.TokenResolver;
import com.github.kjetilv.uplift.json.Tokens;
import com.github.kjetilv.uplift.json.bytes.JsonTokens;
import com.github.kjetilv.uplift.json.callbacks.DefaultJsonSession;

public abstract sealed class AbstractJsonIo<I, O> implements JsonIo<I, O>
        permits ByteBufferJsonIo,
                ByteChannelJsonIo,
                ByteArrayJsonIo,
                BytesSourceJsonIo,
                CharJsonIo,
                MemorySegmentJsonIo,
                StreamJsonIo,
                StringJsonIo {

    private final JsonSession jsonSession;

    AbstractJsonIo(JsonSession jsonSession) {
        this.jsonSession = jsonSession == null ? new DefaultJsonSession() : jsonSession;
    }

    @Override
    public long write(Object object, O out) {
        var sink = bytesSink(out);
        var start = sink.length();
        try (sink) {
            sink.write(object);
        }
        return sink.length() - start;
    }

    @Override
    public Map<String, Object> map(I in) {
        return asMap(in, process(bytesSource(in)));
    }

    @Override
    public List<?> array(I in) {
        return asList(in, process(bytesSource(in)));
    }

    @Override
    public Object read(I in) {
        return process(bytesSource(in));
    }

    @Override
    public Callbacks parse(I in, Callbacks callbacks) {
        return doParse(bytesSource(in), callbacks);
    }

    @Override
    public Callbacks parseMulti(I in, Callbacks callbacks) {
        return doParseMulti(bytesSource(in), callbacks);
    }

    protected Object process(BytesSource bytesSource) {
        if (bytesSource.done()) {
            return null;
        }
        var ref = new AtomicReference<>();
        doParse(bytesSource, jsonSession.callbacks(ref::set));
        return ref.get();
    }

    protected Sink bytesSink(O out) {
        throw new UnsupportedOperationException(this + " does not support write");
    }

    protected BytesSource bytesSource(I in) {
        throw new UnsupportedOperationException(this + " does not support read");
    }

    private static final PullParser JSON_PULL_PARSER = new DefaultPullParser();

    /// Casts a parsed value to a map
    ///
    /// @param source Input that gave the value, used only in the error message
    /// @param json   Parsed value. `null` means empty input
    /// @return The value as a map, or an empty map if the value is `null`
    /// @throws IllegalArgumentException If the value is not a JSON object
    @SuppressWarnings("unchecked")
    protected static Map<String, Object> asMap(Object source, Object json) {
        if (json == null) {
            return Collections.emptySortedMap();
        }
        if (json instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        throw new IllegalArgumentException("Not an object: " + source + " => " + json);
    }

    protected static List<?> asList(Object source, Object json) {
        if (json == null) {
            return Collections.emptyList();
        }
        if (json instanceof List<?> list) {
            return list;
        }
        throw new IllegalArgumentException("Not an array: " + source + " => " + json);
    }

    /// Parses one value. Anything but whitespace after the value is an error; use
    /// [#doParseMulti(BytesSource, Callbacks)] for several values.
    private static Callbacks doParse(BytesSource bytesSource, Callbacks callbacks) {
        var tokens = new JsonTokens(bytesSource, TokenResolver.orDefault(callbacks));
        var result = JSON_PULL_PARSER.pull(tokens, callbacks);
        if (!tokens.done()) {
            throw new ReadException("Unexpected content after value", null, tokens.position());
        }
        return result;
    }

    private static Callbacks doParseMulti(BytesSource bytesSource, Callbacks callbacks) {
        var knownTokens = TokenResolver.orDefault(callbacks);
        Tokens tokens = new JsonTokens(bytesSource, knownTokens);
        var walker = callbacks;
        while (true) {
            walker = JSON_PULL_PARSER.pull(tokens, walker);
            if (tokens.done()) {
                return walker;
            }
            walker = walker.line();
        }
    }
}
