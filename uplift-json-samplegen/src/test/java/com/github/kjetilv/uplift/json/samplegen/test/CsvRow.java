package com.github.kjetilv.uplift.json.samplegen.test;

import com.github.kjetilv.uplift.json.anno.CsvRecord;

@CsvRecord
public record CsvRow(int id, String code, boolean active) {}
