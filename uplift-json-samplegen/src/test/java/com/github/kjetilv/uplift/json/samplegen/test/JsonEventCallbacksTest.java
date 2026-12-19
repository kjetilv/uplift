package com.github.kjetilv.uplift.json.samplegen.test;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.JsonIos;
import com.github.kjetilv.uplift.json.bytes.ByteArrayIntsBytesSource;
import com.github.kjetilv.uplift.json.io.BytesSource;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

public class JsonEventCallbacksTest {
    @Test
    void arr() {
        var source =
                // language=json
                """
                {
                  "els": [1, 2, "a", "b"],
                  "foo": ["tip", true, [ 3, 4 ], []],
                  "bar": [{"zit": "quz"}, 4]
                }
                """;

        BytesSource bytesSource = new ByteArrayIntsBytesSource(source.getBytes());
        var myCallbacks = JsonIos.defaults().parse(bytesSource, callbacks());
        assertThat(((MyCallbacks) myCallbacks).getStuff()).containsExactlyElementsOf(lines("""
            objectStarted
              field:els arrayStarted
                number:1
                number:2
                str:a
                str:b
              arrayEnded
              field:foo arrayStarted
                str:tip
                truth:true
                arrayStarted
                  number:3
                  number:4
                arrayEnded
                arrayStarted
                arrayEnded
              arrayEnded
              field:bar arrayStarted
                objectStarted
                  field:zit str:quz
                objectEnded
              number:4
              arrayEnded
            objectEnded
            """));
    }

    @Test
    void obj() {
        var json =
                // language=json
                """
                {
                  "foo": "bar",
                  "zot": 5,
                  "obj2": {
                    "oops": true
                  }
                }
                """;
        BytesSource bytesSource = new ByteArrayIntsBytesSource(json.getBytes());
        var myCallbacks = (MyCallbacks) JsonIos.defaults().parse(bytesSource, callbacks());
        assertThat(myCallbacks.getStuff()).containsExactlyElementsOf(lines("""
            objectStarted
              field:foo str:bar
              field:zot number:5
              field:obj2 objectStarted
                field:oops truth:true
              objectEnded
            objectEnded
            """));
    }

    @Test
    void parse() {
        var json =
                // language=json
                """
                {
                  "foo": "bar",
                  "zot": 5,
                  "obj2": {
                    "oops": true
                  }
                }
                """;
        BytesSource bytesSource = new ByteArrayIntsBytesSource(json.getBytes());
        var myCallbacks = (MyCallbacks) JsonIos.defaults().parse(bytesSource, callbacks());
        assertThat(myCallbacks.getStuff()).containsExactlyElementsOf(lines("""
            objectStarted
              field:foo str:bar
              field:zot number:5
              field:obj2 objectStarted
                field:oops truth:true
              objectEnded
            objectEnded
            """));
    }

    @Test
    void parseMap() {
        var callbacks = (MyCallbacks) callbacks();
        var json =
                // language=json
                """
                {
                  "foo": "bar",
                  "zot": 5,
                  "obj2": {
                    "oops": true
                  }
                }
                """;
        BytesSource bytesSource = new ByteArrayIntsBytesSource(json.getBytes());
        JsonIos.defaults().parse(bytesSource, callbacks);
    }

    private static final Pattern WS = Pattern.compile("\\s+");

    private static Callbacks callbacks() {
        return new MyCallbacks();
    }

    private static List<String> lines(String text) {
        return Arrays.stream(WS.split(text)).toList();
    }
}
