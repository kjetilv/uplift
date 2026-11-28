package com.github.kjetilv.uplift.edam.throwables;

import module java.base;
import com.github.kjetilv.uplift.edam.Info;
import com.github.kjetilv.uplift.edam.InfoProvider;
import com.github.kjetilv.uplift.edam.internal.Utils.ThrowableUtils;
import com.github.kjetilv.uplift.edam.patterns.Occurrence;
import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.util.Throwables;

public record ThrowableInfoProvider<H extends HashKind<H>>(
    int briefCount
) implements
    InfoProvider<Throwable, Info<Throwable, H>, H> {

    public ThrowableInfoProvider() {
        this(1);
    }

    @Override
    public ThrowableInfo<H> build(
        Throwable item,
        Occurrence<H> occurrence,
        Function<Throwable, String> printer
    ) {
        return new ThrowableInfo<>(
            item,
            occurrence,
            ThrowableUtils.lines(item),
            ThrowableUtils.lines(item, briefCount),
            Throwables.chain(item)
                .map(printer == null ? defaultPrinter() : printer)
                .toList()
        );
    }

    private static Function<Throwable, String> defaultPrinter() {
        return throwable ->
            name(throwable) + ": " + throwable.getMessage();
    }

    private static String name(Throwable throwable) {
        return switch (throwable) {
            case NullPointerException _ -> "NPE";
            case IllegalArgumentException _ -> "IAE";
            case IllegalStateException _ -> "ISE";
            case ArrayIndexOutOfBoundsException _ -> "AIOE";
            case UnsupportedOperationException _ -> "UOE";
            case null -> "null";
            default -> {
                var tc = throwable.getClass();
                yield tc.getModule().getName().equals("java.base")
                    ? tc.getSimpleName()
                    : tc.getName();
            }
        };
    }
}
