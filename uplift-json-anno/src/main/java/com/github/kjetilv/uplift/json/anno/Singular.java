package com.github.kjetilv.uplift.json.anno;

import static java.lang.annotation.ElementType.*;
import static java.lang.annotation.RetentionPolicy.*;

import module java.base;

/// Annotation which names the singular form of objects in a List or array record component.
/// This means e.g. a list of `dice` can get an `addDie` method, if it is annotated with `Singular("die")`.
@Target(RECORD_COMPONENT)
@Retention(SOURCE)
public @interface Singular {
    String value();
}
