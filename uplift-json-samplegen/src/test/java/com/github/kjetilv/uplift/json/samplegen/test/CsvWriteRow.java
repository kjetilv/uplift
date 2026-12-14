package com.github.kjetilv.uplift.json.samplegen.test;

import com.github.kjetilv.uplift.json.anno.CsvRecord;

/// Has nullable values of each CSV type, and a character and an enum, which are written through conversions
@CsvRecord
public record CsvWriteRow(long id, String text, Double amount, Boolean flag, Character mark, CsvKind kind) {}
