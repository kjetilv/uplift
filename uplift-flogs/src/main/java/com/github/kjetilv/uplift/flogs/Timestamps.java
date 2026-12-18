package com.github.kjetilv.uplift.flogs;

import module java.base;

/// Writes a UTC time with milliseconds, always 24 characters, for example `2026-12-17T10:15:30.123Z`. The
/// milliseconds are written also when they are zero.
///
/// A time with a year outside 0000-9999 is written by [DateTimeFormatter#ISO_INSTANT], so its length is
/// different.
final class Timestamps {
    static StringBuilder append(StringBuilder sb, Instant time) {
        var epochSecond = time.getEpochSecond();
        // One unsigned comparison checks both limits: a time before the minimum gives a negative difference,
        // which is larger than the range as an unsigned value.
        if (Long.compareUnsigned(epochSecond - MIN_EPOCH_SECOND, EPOCH_SECOND_RANGE) > 0) {
            return sb.append(isoFormat(time));
        }
        var date = LocalDate.ofEpochDay(Math.floorDiv(epochSecond, SECONDS_PER_DAY));
        var secondOfDay = (int) Math.floorMod(epochSecond, SECONDS_PER_DAY);
        digits(sb, date.getYear(), 4).append('-');
        digits(sb, date.getMonthValue(), 2).append('-');
        digits(sb, date.getDayOfMonth(), 2).append('T');
        digits(sb, secondOfDay / 3600, 2).append(':');
        digits(sb, secondOfDay / 60 % 60, 2).append(':');
        digits(sb, secondOfDay % 60, 2).append('.');
        return digits(sb, time.getNano() / 1_000_000, 3).append('Z');
    }

    private static String isoFormat(Instant time) {
        return DateTimeFormatter.ISO_INSTANT.format(time.truncatedTo(ChronoUnit.MILLIS));
    }

    private Timestamps() {}

    private static final long SECONDS_PER_DAY = 86_400L;
    private static final long MIN_EPOCH_SECOND =
            LocalDate.of(0, 1, 1).atStartOfDay().toEpochSecond(ZoneOffset.UTC);
    private static final long MAX_EPOCH_SECOND =
            LocalDate.of(10_000, 1, 1).atStartOfDay().toEpochSecond(ZoneOffset.UTC) - 1;
    private static final long EPOCH_SECOND_RANGE = MAX_EPOCH_SECOND - MIN_EPOCH_SECOND;
    private static final int[] POWERS = {1, 10, 100, 1000};

    private static StringBuilder digits(StringBuilder sb, int v, int width) {
        for (var divisor = POWERS[width - 1]; divisor > 0; divisor /= 10) {
            sb.append((char) ('0' + v / divisor % 10));
        }
        return sb;
    }
}
