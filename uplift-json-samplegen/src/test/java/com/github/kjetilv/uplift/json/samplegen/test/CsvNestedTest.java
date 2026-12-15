package com.github.kjetilv.uplift.json.samplegen.test;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.kjetilv.uplift.json.rw.CsvRW;
import com.github.kjetilv.uplift.json.samplegen.test.CsvNestedRow.Address;
import com.github.kjetilv.uplift.json.samplegen.test.CsvNestedRow.Person;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CsvNestedTest {

    private static final CsvRW<CsvNestedRow> RW = CsvNestedRowRW.INSTANCE;

    private static final List<CsvNestedRow> ROWS = List.of(
            new CsvNestedRow(1, new Person("Arthur", new Address("Main St", 1234)), "full"),
            new CsvNestedRow(2, null, "no person"),
            new CsvNestedRow(3, new Person("Ford", null), "no address"),
            new CsvNestedRow(4, new Person(null, new Address("Side St", null)), null));

    private static final String CSV = """
        id,name,street,zip_code,note
        1,Arthur,Main St,1234,full
        2,,,,no person
        3,Ford,,,no address
        4,,Side St,,
        """;

    @Test
    void writesNestedValuesAsColumns() {
        assertThat(RW.csvString(ROWS)).isEqualTo(CSV);
    }

    @Test
    void readsNestedValuesFromColumns() {
        assertThat(read(CSV)).isEqualTo(ROWS);
    }

    @Test
    void columnsCanComeInAnyOrder() {
        assertThat(read("""
            zip_code,note,street,id,name
            1234,full,Main St,1,Arthur
            ,no person,,2,
            ,no address,,3,Ford
            ,,Side St,4,
            """)).isEqualTo(ROWS);
    }

    @Test
    void missingNestedColumnsGiveNull() {
        assertThat(read("""
            id,name
            1,Arthur
            2,
            """))
                .containsExactly(
                        new CsvNestedRow(1, new Person("Arthur", null), null), new CsvNestedRow(2, null, null));
    }

    @Test
    void unknownColumnsAreSkipped() {
        assertThat(read("""
            id,person,address,street,extra
            1,x,y,Main St,z
            """))
                .containsExactly(new CsvNestedRow(1, new Person(null, new Address("Main St", null)), null));
    }

    private static List<CsvNestedRow> read(String csv) {
        var rows = new ArrayList<CsvNestedRow>();
        RW.csvReader().read(csv, rows::add);
        return rows;
    }
}
