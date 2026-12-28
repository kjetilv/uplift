package com.github.kjetilv.uplift.json.io.json;

import module java.base;

import com.github.kjetilv.uplift.json.BytesSource;
import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.DefaultPullParser;
import com.github.kjetilv.uplift.json.JsonIo;
import com.github.kjetilv.uplift.json.PullParser;
import com.github.kjetilv.uplift.json.ReadException;
import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.Sink;
import com.github.kjetilv.uplift.json.TokenResolver;
import com.github.kjetilv.uplift.json.Tokens;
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

    @Override
    public Stream<Object> stream(I in) {
        return stream(in, readSession::callbacks);
    }

    @Override
    public <T> Stream<T> stream(I in, Function<Consumer<T>, Callbacks> callbacks) {
        Objects.requireNonNull(callbacks, "callbacks");
        var knownTokens = TokenResolver.orDefault(callbacks.apply(_ -> {}));
        return StreamSupport.stream(
                new ValuesSpliterator<>(
                        new JsonTokens(bytesSource(in), knownTokens), callbacks), false);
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
        while (!tokens.done()) {
            walker = JSON_PULL_PARSER.pull(tokens, walker);
            if (!tokens.done()) {
                walker = walker.line();
            }
        }
        return walker;
    }

    /// Reads one value for each [#tryAdvance(Consumer)]. Each value gets new callbacks, and so a new builder.
    ///
    /// The end of input is checked before a value, not after it. Then a value from an open source, such as a socket,
    /// does not wait for the next one.
    private static final class ValuesSpliterator<T> extends Spliterators.AbstractSpliterator<T> {
        private final Tokens tokens;
        private final Function<Consumer<T>, Callbacks> callbacks;

        private ValuesSpliterator(Tokens tokens, Function<Consumer<T>, Callbacks> callbacks) {
            super(Long.MAX_VALUE, ORDERED);
            this.tokens = tokens;
            this.callbacks = callbacks;
        }

        @Override
        public boolean tryAdvance(Consumer<? super T> action) {
            if (tokens.done()) {
                return false;
            }
            // Callbacks for a record give no result for a number, and several for an array of objects. The first would
            // end the stream too early, and the second would mix values between records
            var results = new ArrayList<T>(1);
            JSON_PULL_PARSER.pull(tokens, callbacks.apply(results::add));
            if (results.size() != 1) {
                throw new ReadException(
                        "Expected one result from value, got " + results.size(), null, tokens.position());
            }
            action.accept(results.getFirst());
            return true;
        }
    }
}
