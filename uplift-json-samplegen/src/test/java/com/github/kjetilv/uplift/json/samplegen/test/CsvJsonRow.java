package com.github.kjetilv.uplift.json.samplegen.test;

import com.github.kjetilv.uplift.json.anno.CsvRecord;
import com.github.kjetilv.uplift.json.anno.JsonRecord;

@JsonRecord
@CsvRecord
public record CsvJsonRow(int id, String code, boolean active) {}
