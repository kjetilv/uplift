package com.github.kjetilv.uplift.json.anno;

import static java.lang.annotation.ElementType.*;
import static java.lang.annotation.RetentionPolicy.*;

import module java.base;

/// Marks a record that is read from CSV. The generated reader class implements `CsvRW`.
///
/// This is a sibling of [JsonRecord]. With only this annotation, the generated class does not implement `JsonRW`.
/// With both annotations, it implements both `CsvRW` and `JsonRW`.
///
/// A CSV row has one value per column, so each component must be a single value: not a record, a map, a list or
/// an array. A record annotated with this is always a root.
@Target(TYPE)
@Retention(SOURCE)
public @interface CsvRecord {
    /// @return Explicit name of the generated factory class. Empty for the default, the record name with the suffix
    /// `RW`. If the record also has [JSON factory class][JsonRecord#factoryClass()], the two must be the same
    String factoryClass() default "";
}
