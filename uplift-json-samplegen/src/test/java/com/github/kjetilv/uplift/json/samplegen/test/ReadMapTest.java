package com.github.kjetilv.uplift.json.samplegen.test;

import static org.assertj.core.api.Assertions.assertThat;

import module java.base;

import com.github.kjetilv.uplift.json.Csv;
import org.junit.jupiter.api.Test;

/// [com.github.kjetilv.uplift.json.rw.RW#read(Map)] for generated classes
class ReadMapTest {

    @Test
    void csvRecordReadsFlatColumns() {
        var csv = "name,id,street,note,zip_code\nArthur,1,Main,42,7\n";

        CsvNestedRow row = CsvNestedRowRW.INSTANCE.read(
                Csv.Io.strings().maps(csv).findFirst().orElseThrow());

        assertThat(row)
                .isEqualTo(new CsvNestedRow(
                        1, new CsvNestedRow.Person("Arthur", new CsvNestedRow.Address("Main", 7)), "42"))
                .isEqualTo(CsvNestedRowRW.INSTANCE.csvReader().read(csv));
    }

    /// The JSON form is used, also when the record is a CSV record
    @Test
    void csvAndJsonRecordReadsNestedMaps() {
        CsvJsonNestedRow row = CsvJsonNestedRowRW.INSTANCE.read(Map.of("id", 1, "person", Map.of("name", "Arthur")));

        assertThat(row).isEqualTo(new CsvJsonNestedRow(1, new CsvJsonNestedRow.Person("Arthur")));
    }
}
