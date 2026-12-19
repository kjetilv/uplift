package com.github.kjetilv.uplift.json.samplegen.test;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.kjetilv.uplift.json.JsonIo;
import com.github.kjetilv.uplift.json.JsonIos;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/// JSON Lines with generated callbacks, through [JsonIo#parseMulti(Object, com.github.kjetilv.uplift.json.Callbacks)].
/// Each line must get a new builder, through [com.github.kjetilv.uplift.json.Callbacks#line()], so that a field that
/// is missing or null in one line does not keep the value from the line before.
class JsonLinesTest {

    @Test
    void eachLineGivesOneRecord() {
        assertThat(parse("""
            {"id": 1, "code": "abc", "active": true}
            {"id": 2, "code": "def", "active": false}
            """)).containsExactly(new CsvJsonRow(1, "abc", true), new CsvJsonRow(2, "def", false));
    }

    @Test
    void missingFieldDoesNotKeepValueFromLineBefore() {
        assertThat(parse("""
            {"id": 1, "code": "abc", "active": true}
            {"id": 2, "active": false}
            """)).containsExactly(new CsvJsonRow(1, "abc", true), new CsvJsonRow(2, null, false));
    }

    @Test
    void nullFieldDoesNotKeepValueFromLineBefore() {
        assertThat(parse("""
            {"id": 1, "code": "abc", "active": true}
            {"id": 2, "code": null, "active": false}
            """)).containsExactly(new CsvJsonRow(1, "abc", true), new CsvJsonRow(2, null, false));
    }

    /// Reusing the callbacks for the next object, without [com.github.kjetilv.uplift.json.Callbacks#line()], must not
    /// lose that object. All fields are given in both objects, because without `line()` the builder is shared.
    @Test
    void reusedCallbacksDoNotLoseTheNextObject() {
        var rows = new ArrayList<CsvJsonRow>();
        var callbacks = CsvJsonRowRW.INSTANCE.callbacks().apply(rows::add);
        JsonIos.strings().parse("{\"id\": 1, \"code\": \"abc\", \"active\": true}", callbacks);
        JsonIos.strings().parse("{\"id\": 2, \"code\": \"def\", \"active\": false}", callbacks);
        assertThat(rows).containsExactly(new CsvJsonRow(1, "abc", true), new CsvJsonRow(2, "def", false));
    }

    private static List<CsvJsonRow> parse(String jsonLines) {
        var rows = new ArrayList<CsvJsonRow>();
        JsonIos.strings()
                .parseMulti(jsonLines, CsvJsonRowRW.INSTANCE.callbacks().apply(rows::add));
        return List.copyOf(rows);
    }
}
