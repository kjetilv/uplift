package com.github.kjetilv.uplift.edam.internal;

import static com.github.kjetilv.uplift.hash.HashKind.K128;
import static com.github.kjetilv.uplift.hash.HashKind.K256;

import module java.base;

import com.github.kjetilv.uplift.edam.HashFun;
import com.github.kjetilv.uplift.edam.Window;
import com.github.kjetilv.uplift.hash.Hash;
import com.github.kjetilv.uplift.hash.HashBuilder;
import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.util.Bytes;

abstract sealed class AbstractOffHeapIndexer<H extends HashKind<H>> extends AbstractIndexer<H>
        permits OffHeapIndexer128, OffHeapIndexer256 {

    @SuppressWarnings("unchecked")
    static <H extends HashKind<H>> Indexer<Hash<H>> hashBuilder(
            Arena arena, Window window, HashBuilder<Bytes, H> hashBuilder, HashFun<Hash<?>> hashFun) {
        return (AbstractOffHeapIndexer<H>)
                switch (hashBuilder.kind()) {
                    case K128 _ -> new OffHeapIndexer128(arena, hashFun, window.count());
                    case K256 _ -> new OffHeapIndexer256(arena, hashFun, window.count());
                };
    }

    AbstractOffHeapIndexer(HashFun<Hash<?>> hashFunction, long items) {
        super(hashFunction, items);
    }

    @Override
    protected abstract Slot<H> slot(long index);
}
