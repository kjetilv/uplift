package com.github.kjetilv.uplift.json.mame;

import module java.base;
import com.github.kjetilv.uplift.edamame.CanonicalValue;
import com.github.kjetilv.uplift.edamame.Canonicalizer;
import com.github.kjetilv.uplift.edamame.HashedTree;
import com.github.kjetilv.uplift.edamame.KeyHandler;
import com.github.kjetilv.uplift.hash.Hash;
import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.json.Callbacks;

/// The root of a parse. Canonicalizes each complete value, and passes it on.
final class ValueClimber<H extends HashKind<H>>
    extends AbstractClimber<H> {

    private final Consumer<Object> onDone;

    private final BiConsumer<Hash<H>, Object> collisionHandler;

    private final Canonicalizer<String, H> canonicalizer;

    ValueClimber(
        HashStrategy<H> hashStrategy,
        Canonicalizer<String, H> canonicalizer,
        KeyHandler<String> keyHandler,
        Consumer<Object> onDone,
        BiConsumer<Hash<H>, Object> collisionHandler
    ) {
        super(hashStrategy, keyHandler);
        this.canonicalizer = Objects.requireNonNull(canonicalizer, "canonicalizer");
        this.onDone = Objects.requireNonNull(onDone, "onDone");
        this.collisionHandler = collisionHandler;
    }

    /// A null value at the root is always passed on. The [null setting][CachingSettings#preserveNulls()]
    /// only applies to values in maps and lists.
    @Override
    public Callbacks nuul() {
        onDone.accept(null);
        return this;
    }

    /// Passes on the canonical value. If a part of the value collides with a different, known value, the
    /// collision handler gets the colliding part. The value is then passed on as parsed, without shared parts.
    @Override
    protected void done(HashedTree<String, H> tree) {
        var canonical = canonicalizer.canonical(tree);
        if (canonical instanceof CanonicalValue.Collision<H>(var hash, var value)) {
            if (collisionHandler == null) {
                throw new IllegalStateException("Unhandled collision: " + hash + " -> " + value);
            }
            collisionHandler.accept(hash, value);
            onDone.accept(tree.unwrap());
        } else {
            onDone.accept(canonical.value());
        }
    }
}
