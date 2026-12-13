package com.github.kjetilv.uplift.json.anno;

import module java.base;

/// Marks a record that is read from CSV. The generated reader class implements `CsvRW`.
///
/// This is a sibling of [JsonRecord]. With only this annotation, the generated class does not implement `JsonRW`.
/// With both annotations, it implements both `CsvRW` and `JsonRW`.
///
/// A CSV row has one value per column, so each component must be a single value: not a record, a map, a list or
/// an array. A record annotated with this is always a root.
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.SOURCE)
public @interface CsvRecord {

    /// @return Name of the generated class. Empty for the default, the record name with the suffix `RW`. If the
    ///     record also has [JsonRecord#factoryClass()], the two must be the same
    String factoryClass() default "";
}
