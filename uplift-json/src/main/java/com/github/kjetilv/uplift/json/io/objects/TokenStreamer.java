package com.github.kjetilv.uplift.json.io.objects;

import static com.github.kjetilv.uplift.json.io.Token.*;

import module java.base;

import com.github.kjetilv.uplift.json.io.Token;
import java.lang.Number;
import java.util.Map.Entry;

/// Gives the tokens of a structure of maps, collections, strings, numbers, booleans and nulls, in the order that a
/// JSON document with the same content has them. Map keys are converted with [String#valueOf(Object)].
///
/// The open maps and collections are on an explicit stack. This way, deep structures do not use the call stack, and
/// each value is read only when its token is asked for.
///
/// Not thread-safe.
final class TokenStreamer implements Iterator<Token> {
    private final Deque<Container> containers = new ArrayDeque<>();
    private final Object object;
    private boolean started;

    TokenStreamer(Object object) {
        this.object = object;
    }

    @Override
    public boolean hasNext() {
        return !(started && containers.isEmpty());
    }

    @Override
    public Token next() {
        if (!started) {
            started = true;
            return begin(object);
        }
        return containers.element().next();
    }

    /// @return The token of a single value, or the first token of a container, which is then the innermost one
    private Token begin(Object value) {
        return switch (value) {
            case null -> NULL;
            case Number number -> new Token.Number(number);
            case String string -> new Str(string);
            case Boolean bool -> bool ? TRUE : FALSE;
            case Map<?, ?> map -> open(new Fields(map.entrySet().iterator()), BEGIN_OBJECT);
            case Collection<?> collection -> open(new Items(collection.iterator()), BEGIN_ARRAY);
            default ->
                throw new IllegalArgumentException("Cannot stream tokens from " + value + " of " + value.getClass());
        };
    }

    private Token open(Container container, Token token) {
        containers.push(container);
        return token;
    }

    private Token close(Token token) {
        containers.pop();
        return token;
    }

    /// A map or collection with tokens left, at least its end token
    private sealed interface Container {
        Token next();
    }

    private final class Items implements Container {
        private final Iterator<?> items;
        /// Whether the next item needs a comma before it
        private boolean separate;

        private Items(Iterator<?> items) {
            this.items = items;
        }

        @Override
        public Token next() {
            if (!items.hasNext()) {
                return close(END_ARRAY);
            }
            if (separate) {
                separate = false;
                return COMMA;
            }
            separate = true;
            return begin(items.next());
        }
    }

    private final class Fields implements Container {
        private final Iterator<? extends Entry<?, ?>> entries;
        private Entry<?, ?> entry;
        private Next next = Next.FIELD;

        private Fields(Iterator<? extends Entry<?, ?>> entries) {
            this.entries = entries;
        }

        @Override
        public Token next() {
            return switch (next) {
                case COLON -> then(Next.VALUE, COLON);
                case VALUE -> then(Next.COMMA, begin(entry.getValue()));
                case COMMA -> entries.hasNext() ? then(Next.FIELD, COMMA) : close(END_OBJECT);
                case FIELD -> entries.hasNext() ? field() : close(END_OBJECT);
            };
        }

        private Token field() {
            entry = entries.next();
            return then(Next.COLON, new Field(String.valueOf(entry.getKey())));
        }

        private Token then(Next next, Token token) {
            this.next = next;
            return token;
        }

        private enum Next {
            FIELD,
            COLON,
            VALUE,
            COMMA
        }
    }
}
