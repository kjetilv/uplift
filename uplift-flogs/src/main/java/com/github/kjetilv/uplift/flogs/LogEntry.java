package com.github.kjetilv.uplift.flogs;

import static java.util.Objects.requireNonNull;

import module java.base;

public record LogEntry(
        Instant time,
        String name,
        String shortName,
        LogLevel logLevel,
        String msg,
        Throwable throwable,
        Object[] args,
        boolean lastArgThrowable,
        long threadId,
        String threadName,
        Boolean virtual,
        Map<String, String> context) {
    /// Creates an entry for the current thread, with the [FlogsContext] in effect. A null message is logged as
    /// `null`, and null arguments as no arguments.
    @SuppressWarnings("deprecation")
    static LogEntry create(Instant time, String name, String shortName, LogLevel level, String msg, Object[] args) {
        var thread = Thread.currentThread();
        var arguments = args == null ? NO_ARGS : args;
        var argumentThrowable = argumentThrowable(arguments);
        return new LogEntry(
                time,
                name,
                shortName,
                level,
                String.valueOf(msg),
                argumentThrowable,
                arguments,
                argumentThrowable != null,
                thread.getId(),
                thread.getName(),
                thread.isVirtual(),
                FlogsContext.get());
    }

    /// The context map is not copied. A null context is the same as an empty context.
    public LogEntry {
        requireNonNull(time, "time");
        requireNonNull(name, "name");
        requireNonNull(shortName, "shortName");
        requireNonNull(logLevel, "logLevel");
        requireNonNull(msg, "msg");
        requireNonNull(args, "args");
        if (lastArgThrowable && args.length == 0) {
            throw new IllegalArgumentException(
                    "No args, yet last arg should be throwable, msg was: `" + msg + "`", throwable);
        }
        context = context == null ? Map.of() : context;
    }

    /// @return The thread name, with common pool workers and virtual threads marked, or an empty string if
    ///     not known
    @Override
    public String threadName() {
        if (threadName == null) {
            return "";
        }
        return threadName.startsWith(WORKER) ? threadName.substring(WORKER.length()) : threadName;
    }

    private static final Object[] NO_ARGS = {};
    private static final String WORKER = "ForkJoinPool.commonPool-worker-";

    private static Throwable argumentThrowable(Object[] args) {
        return args.length > 0 && args[args.length - 1] instanceof Throwable lastArgThrowable ? lastArgThrowable : null;
    }
}
