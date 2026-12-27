package com.github.kjetilv.uplift.json.samplegen.test;

import com.github.kjetilv.uplift.json.anno.CsvRecord;
import com.github.kjetilv.uplift.json.anno.JsonRecord;

/// Has a nested record: a nested object in JSON, and columns in the same row in CSV
@JsonRecord
@CsvRecord
public record CsvJsonNestedRow(int id, Person person) {
    public record Person(String name) {}
}
