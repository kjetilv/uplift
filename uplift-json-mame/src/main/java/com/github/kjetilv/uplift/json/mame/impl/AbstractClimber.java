package com.github.kjetilv.uplift.json.mame.impl;

import module java.base;
import com.github.kjetilv.uplift.edamame.Canonicalizer;
import com.github.kjetilv.uplift.edamame.HashedTree;
import com.github.kjetilv.uplift.edamame.KeyHandler;
import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.Token;

abstract sealed class AbstractClimber<H extends HashKind<H>>
    implements Climber
    permits StructureClimber, ValueClimber {

    private final KeyHandler<String> keyHandler;

    private final HashStrategy<H> hashStrategy;

    private final Canonicalizer<String, H> canonicalizer;

    AbstractClimber(
        HashStrategy<H> hashStrategy,
        Canonicalizer<String, H> canonicalizer,
        KeyHandler<String> keyHandler
    ) {
        this.hashStrategy = Objects.requireNonNull(hashStrategy, "hashStrategy");
        this.canonicalizer = Objects.requireNonNull(canonicalizer, "canonicalizer");
        this.keyHandler = Objects.requireNonNull(keyHandler, "keyHandler");
    }

    @Override
    public final Callbacks objectStarted() {
        return new MapClimber<>(hashStrategy, canonicalizer, keyHandler, this, this::done);
    }

    @Override
    public final Callbacks arrayStarted() {
        return new ListClimber<>(hashStrategy, canonicalizer, keyHandler, this, this::done);
    }

    @Override
    public final Callbacks string(Token.Str str) {
        return doneLeaf(str.value());
    }

    @Override
    public final Callbacks number(Token.Number number) {
        return doneLeaf(number.number());
    }

    @Override
    public final Callbacks bool(boolean bool) {
        return doneLeaf(bool);
    }

    @Override
    public Callbacks nuul() {
        if (hashStrategy.preserveNulls()) {
            done(hashStrategy.getNull());
        }
        return this;
    }

    protected String normalized(Token.Field key) {
        return keyHandler.normalize(key);
    }

    protected KeyHandler<String> keyHandler() {
        return keyHandler;
    }

    protected Canonicalizer<String, H> canonicalizer() {
        return canonicalizer;
    }

    protected abstract void done(HashedTree<String, H> tree);

    private Callbacks doneLeaf(Object object) {
        done(new HashedTree.Leaf<>(hashStrategy.hashLeaf(object), object));
        return this;
    }
}
