package com.github.kjetilv.uplift.json.io.common;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.ReadException;
import com.github.kjetilv.uplift.json.io.pull.DefaultPullParser;
import com.github.kjetilv.uplift.json.io.pull.PullParser;
import com.github.kjetilv.uplift.json.io.pull.Tokens;

/// Reads one value for each [#tryAdvance(Consumer)]. Each value gets new callbacks, and so a new builder.
///
/// The end of input is checked before a value, not after it. Then a value from an open source, such as a socket,
/// does not wait for the next one.
///
/// @param <T> Type of result
public final class ValuesSpliterator<T> extends Spliterators.AbstractSpliterator<T> {
    /// @param tokens    Tokens of a series of values
    /// @param callbacks Creates callbacks that give exactly one result to the consumer
    /// @param <T>       Type of result
    /// @return Lazy stream of results
    public static <T> Stream<T> stream(Tokens tokens, Function<Consumer<T>, Callbacks> callbacks) {
        return StreamSupport.stream(new ValuesSpliterator<>(tokens, callbacks), false);
    }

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
        PULL_PARSER.pull(tokens, callbacks.apply(results::add));
        if (results.size() != 1) {
            throw new ReadException("Expected one result from value, got " + results.size(), null, tokens.position());
        }
        action.accept(results.getFirst());
        return true;
    }

    private static final PullParser PULL_PARSER = new DefaultPullParser();
}
