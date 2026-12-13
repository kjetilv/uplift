package com.github.kjetilv.uplift.json.samplegen.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.kjetilv.uplift.json.io.ReadException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CsvReaderTest {

    @Test
    void typedColumns() {
        var rows = read("""
            id,code,active
            1,01234,true
            2,abc,false
            """);

        assertThat(rows).containsExactly(new CsvRow(1, "01234", true), new CsvRow(2, "abc", false));
    }

    @Test
    void emptyCellDoesNotKeepValueFromPreviousRow() {
        var rows = read("""
            id,code,active
            1,abc,true
            2,,false
            """);

        assertThat(rows).containsExactly(new CsvRow(1, "abc", true), new CsvRow(2, null, false));
    }

    @Test
    void columnsMatchHeaderNamesAndUnknownColumnsAreSkipped() {
        var rows = read("""
            active,unknown,code,id
            true,x,abc,1
            """);

        assertThat(rows).containsExactly(new CsvRow(1, "abc", true));
    }

    @Test
    void lastRowWithoutLineEnd() {
        assertThat(read("id,code,active\n1,abc,true")).containsExactly(new CsvRow(1, "abc", true));
    }

    @Test
    void crLfLineEnds() {
        assertThat(read("id,code,active\r\n1,abc,true\r\n2,def,false\r\n"))
                .containsExactly(new CsvRow(1, "abc", true), new CsvRow(2, "def", false));
    }

    @Test
    void blankLinesAreIgnored() {
        assertThat(read("id,code,active\n\n1,abc,true\n\r\n\n")).containsExactly(new CsvRow(1, "abc", true));
    }

    @Test
    void headerOnlyGivesNoRows() {
        assertThat(read("id,code,active\n")).isEmpty();
        assertThat(read("id,code,active")).isEmpty();
        assertThat(read("")).isEmpty();
    }

    @Test
    void quotedCells() {
        var rows = read("""
            id,code,active
            1,"a,b",true
            2,"say ""hi""\",false
            3,"two
            lines",true
            4,"",false
            """);

        assertThat(rows)
                .containsExactly(
                        new CsvRow(1, "a,b", true),
                        new CsvRow(2, "say \"hi\"", false),
                        new CsvRow(3, "two\nlines", true),
                        new CsvRow(4, "", false));
    }

    @Test
    void signedAndZeroPaddedNumbers() {
        assertThat(read("id,code,active\n007,a,true\n+5,b,true\n-3,c,true\n"))
                .containsExactly(new CsvRow(7, "a", true), new CsvRow(5, "b", true), new CsvRow(-3, "c", true));
    }

    @Test
    void readSingleRow() {
        assertThat(CsvRowRW.INSTANCE.csvReader().read("id,code,active\n1,abc,true\n"))
                .isEqualTo(new CsvRow(1, "abc", true));
    }

    @Test
    void invalidInputFails() {
        assertThatThrownBy(() -> read("id,code,active\n1,abc\n"))
                .isInstanceOf(ReadException.class)
                .hasMessageContaining("Too few cells");
        assertThatThrownBy(() -> read("id,code,active\n1,abc,true,x\n"))
                .isInstanceOf(ReadException.class)
                .hasMessageContaining("Too many cells");
        assertThatThrownBy(() -> read("id,code,active\nx,abc,true\n"))
                .isInstanceOf(ReadException.class)
                .hasMessageContaining("Invalid number");
        assertThatThrownBy(() -> read("id,code,active\n1,abc,yes\n"))
                .isInstanceOf(ReadException.class)
                .hasMessageContaining("Invalid boolean");
        assertThatThrownBy(() -> read("id,code,active\n1,\"abc,true\n"))
                .isInstanceOf(ReadException.class)
                .hasMessageContaining("Unterminated quoted cell");
        assertThatThrownBy(() -> CsvRowRW.INSTANCE.csvReader().read("id,code,active\n1,a,true\n2,b,true\n"))
                .isInstanceOf(IllegalStateException.class);
    }

    private static List<CsvRow> read(String csv) {
        var rows = new ArrayList<CsvRow>();
        CsvRowRW.INSTANCE.csvReader().read(csv, rows::add);
        return rows;
    }
}
