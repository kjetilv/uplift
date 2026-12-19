package com.github.kjetilv.uplift.json.test.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.STRING;

import com.github.kjetilv.uplift.json.JsonIos;
import org.junit.jupiter.api.Test;

public class JsonLinesTest {
    @Test
    void parse() {
        var parse = (MyMultiCallbacks) JsonIos.strings()
                .parseMulti(
                        // language=jsonl
                        """
                        { "foo": "bar", "a": "b" }
                        { "zot":  "zip" }
                        { "zot":  "zot", "a": [ 2, 3, true, "yikes"] }
                        """, new MyMultiCallbacks());
        assertThat(parse.getStuff())
                .hasSize(3)
                .allSatisfy(tokens ->
                        assertThat(tokens).first().asInstanceOf(STRING).startsWith("objectStarted"));
    }
}
