package com.github.kjetilv.uplift.json.samplegen.test;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.kjetilv.uplift.json.Csv;
import com.github.kjetilv.uplift.json.io.TokenResolver;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/// [com.github.kjetilv.uplift.json.CsvIo#parseRecords(Object, com.github.kjetilv.uplift.json.Callbacks)] with
/// generated callbacks, which have a
/// [TokenResolver], so the columns get the types of the record fields
class CsvParseRecordsTest {

    @Test
    void generatedCallbacksGetTypedColumns() {
        assertThat(parse("""
            id,code,active
            1,01234,true
            2,abc,false
            """)).containsExactly(new CsvRow(1, "01234", true), new CsvRow(2, "abc", false));
    }

    /// Each line gets a new builder, through [com.github.kjetilv.uplift.json.Callbacks#line()], so an empty cell does
    /// not keep the value from the line before
    @Test
    void emptyCellDoesNotKeepValueFromLineBefore() {
        assertThat(parse("""
            id,code,active
            1,abc,true
            2,,false
            """)).containsExactly(new CsvRow(1, "abc", true), new CsvRow(2, null, false));
    }

    @Test
    void unknownColumnsAreSkipped() {
        assertThat(parse("""
            extra,active,id,code
            x,true,1,abc
            """)).containsExactly(new CsvRow(1, "abc", true));
    }

    @Test
    void headerOnlyGivesNoRecords() {
        assertThat(parse("id,code,active\n")).isEmpty();
    }

    private static List<CsvRow> parse(String csv) {
        var rows = new ArrayList<CsvRow>();
        Csv.Io.strings().parseRecords(csv, CsvRowRW.INSTANCE.callbacks().apply(rows::add));
        return List.copyOf(rows);
    }
}
