package com.github.kjetilv.uplift.json.runtime;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.io.Token;
import com.github.kjetilv.uplift.json.io.TokenResolver;
import com.github.kjetilv.uplift.json.io.TokenType;

public final class PresetCallbacks<B extends Supplier<R>, R extends Record> implements Callbacks {
    private final Supplier<B> builders;
    private final B builder;
    private final Callbacks parent;
    private final Consumer<R> onDone;
    private final TokenResolver tokenResolver;
    private final Map<Token.Field, BiConsumer<B, ? extends Number>> numbers;
    private final Map<Token.Field, BiConsumer<B, String>> strings;
    private final Map<Token.Field, BiConsumer<B, Boolean>> booleans;
    private final Map<Token.Field, BiFunction<Callbacks, B, Callbacks>> objects;
    private Token.Field currentField;

    /// @param builders Creates a builder for each object. See [#line()]
    public PresetCallbacks(
            Supplier<B> builders,
            Callbacks parent,
            Map<Token.Field, BiConsumer<B, ? extends Number>> numbers,
            Map<Token.Field, BiConsumer<B, String>> strings,
            Map<Token.Field, BiConsumer<B, Boolean>> booleans,
            Map<Token.Field, BiFunction<Callbacks, B, Callbacks>> objects,
            Consumer<R> onDone,
            TokenResolver tokenResolver) {
        this.builders = builders;
        this.builder = builders.get();
        this.parent = parent;
        this.numbers = numbers;
        this.strings = strings;
        this.booleans = booleans;
        this.objects = objects;
        this.onDone = onDone;
        this.tokenResolver = tokenResolver;
    }

    @Override
    public Callbacks objectStarted() {
        if (currentField == null) {
            return this;
        }
        var fun = objects.get(currentField);
        return fun == null ? new NullCallbacks(this) : fun.apply(this, builder);
    }

    @Override
    public Callbacks field(Token.Field token) {
        currentField = token;
        return this;
    }

    @Override
    public Callbacks objectEnded() {
        // Without this, a caller that reuses these callbacks for the next object, without line(), would get that
        // object handed to the nested callbacks of the last field, and lose it
        currentField = null;
        onDone.accept(builder.get());
        return parent == null ? this : parent;
    }

    @Override
    public Callbacks string(Token.Str token) {
        if (currentField == null) {
            return fail();
        }
        var consumer = strings.get(currentField);
        if (consumer != null) {
            build(consumer, token.value());
        }
        return this;
    }

    @Override
    public Callbacks number(Token.Number number) {
        var consumer = numberConsumer();
        if (consumer != null) {
            build(consumer, number.number());
        }
        return this;
    }

    @Override
    public Callbacks bool(boolean bool) {
        var consumer = booleans.get(currentField);
        if (consumer != null) {
            build(consumer, bool);
        }
        return this;
    }

    /// Starts a new object, with a new builder, for the next line of multi-line input. Without this, the next
    /// object would get the values of this one in the fields where it has none.
    @Override
    public Callbacks line() {
        return new PresetCallbacks<>(builders, parent, numbers, strings, booleans, objects, onDone, tokenResolver);
    }

    @Override
    public Optional<TokenResolver> tokenResolver() {
        return Optional.ofNullable(tokenResolver);
    }

    /// Strings are checked first. A field that takes both strings and numbers, such as a [BigDecimal], then
    /// gets the text as it is.
    @Override
    public TokenType valueType(Token.Field field) {
        if (strings.containsKey(field)) {
            return TokenType.STRING;
        }
        if (numbers.containsKey(field)) {
            return TokenType.NUMBER;
        }
        if (booleans.containsKey(field)) {
            return TokenType.BOOL;
        }
        if (objects.containsKey(field)) {
            return TokenType.BEGIN_OBJECT;
        }
        return null;
    }

    @Override
    public List<Token.Field> nestedFields() {
        return List.copyOf(objects.keySet());
    }

    @Override
    public Callbacks nested(Token.Field field) {
        var fun = objects.get(field);
        return fun == null ? null : fun.apply(this, builder);
    }

    private <V, S extends V> void build(BiConsumer<B, V> consumer, S value) {
        try {
            consumer.accept(builder, value);
        } catch (Exception e) {
            throw new IllegalStateException(
                    this + ": Failed to set " + value + (value == null ? "" : " of " + value.getClass()), e);
        }
    }

    @SuppressWarnings("unchecked")
    private <N extends Number> BiConsumer<B, N> numberConsumer() {
        return (BiConsumer<B, N>) numbers.get(currentField);
    }

    private <X> X fail() {
        throw new IllegalStateException("Unexpected object value for `" + currentField + '`');
    }

    private record NullCallbacks(Callbacks parent) implements Callbacks {
        @Override
        public Callbacks objectEnded() {
            return parent;
        }
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + builder + " -> " + parent + "]";
    }
}
