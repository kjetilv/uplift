package com.github.kjetilv.uplift.json.io.json;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.JsonIo;
import com.github.kjetilv.uplift.json.ReadException;
import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.io.BytesSource;
import com.github.kjetilv.uplift.json.io.Sink;
import com.github.kjetilv.uplift.json.io.TokenResolver;
import com.github.kjetilv.uplift.json.io.common.ValuesSpliterator;
import com.github.kjetilv.uplift.json.io.pull.DefaultPullParser;
import com.github.kjetilv.uplift.json.io.pull.PullParser;
import com.github.kjetilv.uplift.json.io.pull.Tokens;
import com.github.kjetilv.uplift.json.io.source.JsonTokens;

public abstract sealed class AbstractJsonIo<I, O> implements JsonIo<I, O>
        permits ByteBufferJsonIo,
                ByteChannelJsonIo,
                ByteArrayJsonIo,
                BytesSourceJsonIo,
                CharJsonIo,
                MemorySegmentJsonIo,
                StreamJsonIo,
                StringJsonIo {

    private final ReadSession readSession;

    AbstractJsonIo(ReadSession readSession) {
        this.readSession = readSession == null ? ReadSession.createDefault() : readSession;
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
    public Object object(I in) {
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

    @Override
    public Stream<Object> objects(I in) {
        return stream(in, readSession::callbacks);
    }

    @Override
    @SuppressWarnings("unchecked")
    public Stream<Map<String, Object>> maps(I in) {
        return values(
                bytesSource(in), "object", value -> value instanceof Map<?, ?> map ? (Map<String, Object>) map : null);
    }

    @Override
    public Stream<List<?>> arrays(I in) {
        return values(bytesSource(in), "array", value -> value instanceof List<?> list ? list : null);
    }

    @Override
    public <T> Stream<T> stream(I in, Function<Consumer<T>, Callbacks> callbacks) {
        Objects.requireNonNull(callbacks, "callbacks");
        return values(bytesSource(in), callbacks);
    }

    protected Object process(BytesSource bytesSource) {
        if (bytesSource.done()) {
            return null;
        }
        var ref = new AtomicReference<>();
        doParse(bytesSource, readSession.callbacks(ref::set));
        return ref.get();
    }

    protected Sink bytesSink(O out) {
        throw new UnsupportedOperationException(this + " does not support write");
    }

    protected BytesSource bytesSource(I in) {
        throw new UnsupportedOperationException(this + " does not support read");
    }

    /// Lazy stream of session values of one type
    ///
    /// @param bytesSource Source
    /// @param expected    Name of the JSON type, for the error message
    /// @param cast        Casts a value, or gives null if it has another type
    private <T> Stream<T> values(BytesSource bytesSource, String expected, Function<Object, T> cast) {
        return values(
                bytesSource,
                onDone -> readSession.callbacks(value -> {
                    var result = cast.apply(value);
                    if (result == null) {
                        throw new ReadException("Expected " + expected, "<" + value + ">", bytesSource.position());
                    }
                    onDone.accept(result);
                }));
    }

    private static final PullParser JSON_PULL_PARSER = new DefaultPullParser();

    /// Casts a parsed value to a map
    ///
    /// @param source Input that gave the value, used only in the error message
    /// @param json   Parsed value. `null` means empty input
    /// @return The value as a map, or an empty map if the value is `null`
    /// @throws IllegalArgumentException If the value is not a JSON object
    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object source, Object json) {
        if (json == null) {
            return Collections.emptySortedMap();
        }
        if (json instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        throw new IllegalArgumentException("Not an object: " + source + " => " + json);
    }

    private static List<?> asList(Object source, Object json) {
        if (json == null) {
            return Collections.emptyList();
        }
        if (json instanceof List<?> list) {
            return list;
        }
        throw new IllegalArgumentException("Not an array: " + source + " => " + json);
    }

    private static <T> Stream<T> values(BytesSource bytesSource, Function<Consumer<T>, Callbacks> callbacks) {
        var knownTokens = TokenResolver.orDefault(callbacks.apply(_ -> {}));
        return ValuesSpliterator.stream(new JsonTokens(bytesSource, knownTokens), callbacks);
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
        while (!tokens.done()) {
            walker = JSON_PULL_PARSER.pull(tokens, walker);
            if (!tokens.done()) {
                walker = walker.line();
            }
        }
        return walker;
    }
}
