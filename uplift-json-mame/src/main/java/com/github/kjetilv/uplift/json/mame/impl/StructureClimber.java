package com.github.kjetilv.uplift.json.mame.impl;

import module java.base;
import com.github.kjetilv.uplift.edamame.CanonicalValue;
import com.github.kjetilv.uplift.edamame.Canonicalizer;
import com.github.kjetilv.uplift.edamame.HashedTree;
import com.github.kjetilv.uplift.edamame.KeyHandler;
import com.github.kjetilv.uplift.hash.HashBuilder;
import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.util.Bytes;

abstract sealed class StructureClimber<H extends HashKind<H>>
    extends AbstractClimber<H>
    permits ListClimber, MapClimber {

    private final Supplier<HashBuilder<Bytes, H>> newBuilder;

    private final Callbacks parent;

    private final Consumer<HashedTree<String, H>> onDone;

    StructureClimber(
        HashStrategy<H> hashStrategy,
        Canonicalizer<String, H> canonicalizer,
        KeyHandler<String> keyHandler,
        Consumer<HashedTree<String, H>> onDone,
        Callbacks parent
    ) {
        super(hashStrategy, canonicalizer, keyHandler);
        this.onDone = onDone;
        this.parent = parent;
        this.newBuilder = hashStrategy.supplier();
    }

    /// Keeps a completed child in its canonical form. The child is canonicalized as soon as it is complete,
    /// so that its parsed form can be released before the document is complete, and so that a duplicate is
    /// replaced by the shared instance at once.
    ///
    /// A child that collides with a known value is kept as it is. The root then finds the collision again,
    /// and reports it.
    @Override
    protected final void done(HashedTree<String, H> tree) {
        set(tree instanceof HashedTree.Null<String, H>
            ? tree
            : canonicalPart(tree)
        );
    }

    /// The structure is hashed when it is complete, from the children it actually holds.
    ///
    /// @return Parent callbacks
    protected Callbacks close() {
        onDone.accept(hashedTree(newBuilder.get()));
        return parent;
    }

    /// @param builder New hash builder
    /// @return Hashed tree for the completed structure
    protected abstract HashedTree<String, H> hashedTree(HashBuilder<Bytes, H> builder);

    protected abstract void set(HashedTree<String, H> tree);

    private HashedTree<String, H> canonicalPart(HashedTree<String, H> tree) {
        var canonical = canonicalizer().canonical(tree);
        return canonical instanceof CanonicalValue.Collision<H>
            ? tree
            : new HashedTree.Canonical<>(canonical);
    }
}
