package com.github.kjetilv.uplift.util;

import module java.base;

/// Represents a range. Also capable of expressing it as an HTTP [byte range header][#rangeRequestHeader()].
public record Range(Long start, Long exclusiveEnd, Long length) {
    public static Optional<Range> read(String value) {
        return Stream.ofNullable(value)
                .map(COMMA::split)
                .filter(strings -> strings.length > 0)
                .flatMap(Arrays::stream)
                .filter(string -> !string.isBlank())
                .map(String::trim)
                .flatMap(Range::ranges)
                .reduce(Range::combine);
    }

    public Range(Long start, Long exclusiveEnd) {
        this(start, exclusiveEnd, null);
    }

    public Range {
        Objects.requireNonNull(start, "start");
        if (exclusiveEnd != null && start > exclusiveEnd) {
            throw new IllegalArgumentException("Invalid range: " + start + "-" + exclusiveEnd);
        }
    }

    public Range withLength(long length) {
        return new Range(start, exclusiveEnd, length);
    }

    public String rangeRequestHeader() {
        return BYTES_PREAMBLE + start + "-" + (exclusiveEnd == null ? "" : exclusiveEnd - 1);
    }

    private Range combine(Range range) {
        return new Range(
                Math.min(start(), range.start()),
                exclusiveEnd() == null || range.exclusiveEnd == null
                        ? null
                        : Math.max(exclusiveEnd(), range.exclusiveEnd()),
                length() == null || range.length() == null ? null : Math.max(length(), range.length()));
    }

    private static final String BYTES_PREAMBLE = "bytes=";
    private static final int BYTES_PREAMBLE_LENGTH = BYTES_PREAMBLE.length();
    private static final Pattern COMMA = Pattern.compile(",");

    private static Stream<Range> ranges(String header) {
        return header.startsWith(BYTES_PREAMBLE)
                ? rangeStream(header.substring(BYTES_PREAMBLE_LENGTH).trim())
                : Stream.empty();
    }

    private static Stream<Range> rangeStream(String range) {
        var dashIndex = range.indexOf('-');
        if (dashIndex < 0) {
            return Stream.empty();
        }
        var start = dashIndex == 0 ? null : Long.parseLong(range.substring(0, dashIndex));
        var exclusiveEnd = range.endsWith("-") ? null : Long.parseLong(range.substring(dashIndex + 1)) + 1;
        return start == null || exclusiveEnd == null || start < exclusiveEnd
                ? Stream.of(new Range(start, exclusiveEnd))
                : Stream.empty();
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "["
                + (start == null ? "" : Print.bytes(start))
                + "-"
                + (exclusiveEnd == null ? "" : Print.bytes(exclusiveEnd))
                + "]";
    }
}
