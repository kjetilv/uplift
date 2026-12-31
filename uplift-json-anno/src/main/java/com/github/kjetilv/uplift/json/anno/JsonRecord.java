package com.github.kjetilv.uplift.json.anno;

import static java.lang.annotation.RetentionPolicy.*;

import module java.base;

/// Marks a record that is read from JSON. The generated reader class implements `JsonRW`,
/// for [root][#root()] types.
///
/// This is a sibling of [CsvRecord]. With only this annotation, the generated class does not implement `CsvRW`.
/// With both annotations, it implements both `CsvRW` and `JsonRW`.
@Retention(SOURCE)
public @interface JsonRecord {
    /// A root record gets its own factory class.  To customize this class,
    /// [set an explicit factory class][#factoryClass()].
    boolean root() default true;
    /// @return Explicit name of the generated factory class. Empty for the default, the record name with the suffix
    /// `RW`. If the record also has [a CSV factory class][CsvRecord#factoryClass()], the two must be the same.
    /// Ignored for non-[root][#root()] types.
    String factoryClass() default "";
}
