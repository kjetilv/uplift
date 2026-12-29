package com.github.kjetilv.uplift.json.io;

import com.github.kjetilv.uplift.json.Callbacks;

public interface PullParser {
    Callbacks pull(Tokens tokens, Callbacks callbacks);
}
