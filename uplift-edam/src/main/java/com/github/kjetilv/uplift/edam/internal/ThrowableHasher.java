package com.github.kjetilv.uplift.edam.internal;

import module java.base;

import com.github.kjetilv.uplift.hash.Hash;
import com.github.kjetilv.uplift.hash.HashBuilder;
import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.util.Bytes;
import com.github.kjetilv.uplift.util.Throwables;

public final class ThrowableHasher<H extends HashKind<H>> implements Hasher<Throwable, H> {

    private final HashBuilder<Bytes, H> hashBuilder;

    private final boolean messages;

    private final Lock lock = new ReentrantLock();

    private final HashBuilder<String, H> strings;

    private final HashBuilder<Integer, H> ints;

    public ThrowableHasher(boolean messages, HashBuilder<Bytes, H> hashBuilder) {
        this.hashBuilder = Objects.requireNonNull(hashBuilder, "idBuilder");
        this.strings = this.hashBuilder.map(ThrowableHasher::bytes);
        this.ints = this.hashBuilder.map(Bytes.intToBytes());
        this.messages = messages;
    }

    @Override
    public Hash<H> hash(Throwable throwable) {
        Objects.requireNonNull(throwable, "throwable");
        var chain = Throwables.chain(throwable).toList();
        lock.lock();
        try {
            return hash(chain);
        } finally {
            lock.unlock();
        }
    }

    private Hash<H> hash(List<Throwable> chain) {
        chain.forEach(this::hashSingle);
        return hashBuilder.build();
    }

    private void hashSingle(Throwable t) {
        strings.hash(t.getClass().getName());
        if (messages) {
            strings.hash(t.getMessage());
        }
        var st = t.getStackTrace();
        ints.hash(st.length);
        for (var el : st) {
            strings(el).forEach(strings::hash);
            ints.hash(el.getLineNumber());
        }
    }

    private static Stream<String> strings(StackTraceElement el) {
        return Stream.of(
                el.getClassName(),
                el.getMethodName(),
                el.getFileName(),
                el.getModuleName(),
                el.getModuleVersion(),
                el.getClassLoaderName(),
                String.valueOf(el.getLineNumber()));
    }

    private static Bytes bytes(String string) {
        return string == null ? null : Bytes.from(string);
    }
}
