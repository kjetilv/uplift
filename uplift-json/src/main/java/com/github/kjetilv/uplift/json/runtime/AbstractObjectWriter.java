package com.github.kjetilv.uplift.json.runtime;

import module java.base;

import com.github.kjetilv.uplift.hash.Hash;
import com.github.kjetilv.uplift.json.io.FieldEvents;
import com.github.kjetilv.uplift.json.io.ObjectWriter;

@SuppressWarnings({"MethodMayBeStatic", "unused"})
public abstract class AbstractObjectWriter<R extends Record> implements ObjectWriter<R> {
    @Override
    public final FieldEvents write(R object, FieldEvents events) {
        try {
            return doWrite(object, events);
        } finally {
            events.done();
        }
    }

    protected String value(String value) {
        var contents = value.indexOf('"') >= 0 ? QUOTE.matcher(value).replaceAll("\\\\\"") : value;
        return "\"%s\"".formatted(contents);
    }

    protected String value(Character value) {
        return String.valueOf(value);
    }

    protected String value(Boolean value) {
        return value.toString();
    }

    protected String value(Number value) {
        return value.toString();
    }

    protected String value(Enum<?> value) {
        return value.name();
    }

    protected String value(LocalDate value) {
        return value.toString();
    }

    protected String value(LocalDateTime value) {
        return value.toString();
    }

    protected String value(OffsetDateTime value) {
        return value.toString();
    }

    protected String value(UUID value) {
        return value.toString();
    }

    protected String value(Hash<?> value) {
        return value.digest();
    }

    protected String value(URI value) {
        return value.toASCIIString();
    }

    protected String value(URL value) {
        return value.toExternalForm();
    }

    protected long value(Instant value) {
        return value.toEpochMilli();
    }

    protected String value(Duration value) {
        return value.toString();
    }

    protected abstract FieldEvents doWrite(R object, FieldEvents events);

    private static final Pattern QUOTE = Pattern.compile("\"");
}
