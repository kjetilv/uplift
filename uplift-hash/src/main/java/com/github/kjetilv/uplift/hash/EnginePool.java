package com.github.kjetilv.uplift.hash;

import module java.base;

/// Fixed set of slots, each empty or holding an idle [DigestEngine]. Accessed without locks and without
/// allocation. Threads start at different slots.
///
/// An engine that is released when all slots are full is dropped. Engines that hold native memory must free it when
/// they become unreachable.
final class EnginePool {

    private final Supplier<DigestEngine> factory;

    private final AtomicReferenceArray<DigestEngine> slots = new AtomicReferenceArray<>(SLOTS);

    EnginePool(Supplier<DigestEngine> factory) {
        this.factory = Objects.requireNonNull(factory, "factory");
    }

    DigestEngine acquire() {
        var start = start();
        for (var i = 0; i < SLOTS; i++) {
            var slot = start + i & SLOTS - 1;
            if (slots.getPlain(slot) != null) {
                var engine = slots.getAndSet(slot, null);
                if (engine != null) {
                    return engine;
                }
            }
        }
        return factory.get();
    }

    /// @param engine An engine that is ready for new input
    void release(DigestEngine engine) {
        var start = start();
        for (var i = 0; i < SLOTS; i++) {
            var slot = start + i & SLOTS - 1;
            if (slots.getPlain(slot) == null && slots.compareAndSet(slot, null, engine)) {
                return;
            }
        }
    }

    private static final int SLOTS = 32;

    private static int start() {
        return (int) Thread.currentThread().threadId() * 7 & SLOTS - 1;
    }
}
