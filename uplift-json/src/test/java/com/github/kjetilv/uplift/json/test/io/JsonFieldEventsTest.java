package com.github.kjetilv.uplift.json.test.io;

import com.github.kjetilv.uplift.json.io.sink.StringSink;
import com.github.kjetilv.uplift.json.rw.json.JsonFieldEvents;
import org.junit.jupiter.api.Test;

class JsonFieldEventsTest {
    @Test
    void writeString() {
        var sb = new StringBuilder();
        var events = new JsonFieldEvents(new StringSink(sb));
        events.string("bar", "zot");
        events.string("foo", "belle de nature - The New Rijksmuseum - Filmworks\\21 -");
        events.done();
        System.out.println(sb);
    }
}
