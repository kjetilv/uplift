package com.github.kjetilv.uplift.json.test.rw;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.kjetilv.uplift.json.CsvFormat;
import com.github.kjetilv.uplift.json.io.Sinks;
import com.github.kjetilv.uplift.json.rw.csv.CsvFieldEvents;
import java.util.List;
import org.junit.jupiter.api.Test;

class CsvFieldEventsTest {

    @Test
    void nestedValuesAreRejected() {
        var events = new CsvFieldEvents(Sinks.string(new StringBuilder()), CsvFormat.COMMA);
        assertThatThrownBy(() -> events.numberArray("values", new int[] {1}))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessageContaining("has no form for `values`, it is an array");
        assertThatThrownBy(() -> events.stringArray("names", List.of("a")))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessageContaining("has no form for `names`, it is a list");
    }
}
