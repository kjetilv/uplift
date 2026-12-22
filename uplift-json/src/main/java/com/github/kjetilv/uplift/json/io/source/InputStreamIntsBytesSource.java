package com.github.kjetilv.uplift.json.io.source;

import module java.base;

/// Source over an input stream, read in chunks
public final class InputStreamIntsBytesSource extends AbstractIntsBytesSource {
    public InputStreamIntsBytesSource(InputStream stream) {
        super(ByteInput.of(stream));
    }
}
