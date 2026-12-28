package com.github.kjetilv.uplift.util;

import module java.base;

public final class Throwables {
    public static String summary(Throwable throwable) {
        return chain(throwable).map(Throwable::toString).collect(Collectors.joining(" -> "));
    }

    /// @param e Exception
    /// @return True if the exception, or one of its causes, shows that the client closed the connection. An
    ///         [IOException] without a message, such as [ClosedChannelException], does not show this.
    public static boolean clientFailure(Exception e) {
        return chain(e).filter(IOException.class::isInstance)
                .map(Throwable::getMessage)
                .filter(Objects::nonNull)
                .anyMatch(IO_EXCEPTION_MESSAGES::contains);
    }

    public static Stream<Throwable> chain(Throwable t) {
        return chain(t, false);
    }

    @SuppressWarnings("SameParameterValue")
    public static Stream<Throwable> chain(Throwable throwable, boolean simple) {
        if (throwable == null) {
            return Stream.empty();
        }
        var chain = Stream.iterate(throwable, Throwables::hasNext, Throwable::getCause);
        if (simple) {
            return chain;
        }
        return chain.flatMap(
                element -> Stream.concat(Stream.of(element), suppressed(element).flatMap(Throwables::chain)));
    }

    private Throwables() {}

    private static final Set<String> IO_EXCEPTION_MESSAGES =
            Set.of("Broken pipe", "Connection reset by peer", "Connection reset");

    private static boolean hasNext(Throwable throwable) {
        return throwable != null && throwable.getCause() != throwable;
    }

    private static Stream<Throwable> suppressed(Throwable throwable) {
        return Stream.ofNullable(throwable.getSuppressed()).flatMap(Arrays::stream);
    }
}
