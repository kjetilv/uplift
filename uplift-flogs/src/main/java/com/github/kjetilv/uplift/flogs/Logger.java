package com.github.kjetilv.uplift.flogs;

public interface Logger {
    default String name() {
        return name(false);
    }

    boolean isEnabled(LogLevel logLevel);

    void log(LogLevel logLevel, String format, Object... arguments);

    String name(boolean shorten);
}
