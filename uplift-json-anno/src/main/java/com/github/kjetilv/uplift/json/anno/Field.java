package com.github.kjetilv.uplift.json.anno;

import static java.lang.annotation.ElementType.*;
import static java.lang.annotation.RetentionPolicy.*;

import module java.base;

/// Name of the field in its on-the-wire form. If not set, the field name is used.
@Target(RECORD_COMPONENT)
@Retention(SOURCE)
public @interface Field {
    String value();
}
