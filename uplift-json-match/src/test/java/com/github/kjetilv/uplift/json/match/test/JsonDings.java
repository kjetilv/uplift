package com.github.kjetilv.uplift.json.match.test;

import com.github.kjetilv.uplift.json.Json;

final class JsonDings {

    public static String write(Object json) {
        return Json.write(json);
    }

    static Object json(String content) {
        return Json.Io.strings().read(content);
    }

    static Object map(String content) {
        return Json.Io.strings().read(content);
    }

    private JsonDings() {}
}
