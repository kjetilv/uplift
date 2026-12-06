package com.github.kjetilv.uplift.json.mame.impl;

import com.github.kjetilv.uplift.edamame.HashedTree;
import com.github.kjetilv.uplift.hash.Hash;
import com.github.kjetilv.uplift.hash.HashBuilder;
import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.util.Bytes;

import java.util.function.Supplier;

interface HashStrategy<H extends HashKind<H>> {

    Hash<H> hashLeaf(Object object);

    Supplier<HashBuilder<Bytes, H>> supplier();

    boolean preserveNulls();

    HashedTree<String, H> getNull();
}
