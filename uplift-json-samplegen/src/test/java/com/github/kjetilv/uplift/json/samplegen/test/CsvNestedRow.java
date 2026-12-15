package com.github.kjetilv.uplift.json.samplegen.test;

import com.github.kjetilv.uplift.json.anno.CsvRecord;
import com.github.kjetilv.uplift.json.anno.Field;

/// Has a nested record, which has a nested record of its own. Their values are columns in the same row
@CsvRecord
public record CsvNestedRow(int id, Person person, String note) {

    public record Person(String name, Address address) {}

    public record Address(String street, @Field("zip_code") Integer zip) {}
}
