package com.github.kjetilv.uplift.json.runtime.impl;

import module java.base;

/// Fast parsing of the common ISO forms of dates and times. Each method gives the same results and the same
/// exceptions as the `parse` method of its type: it reads the common forms directly, and gives any other text, and
/// any value that does not exist, to that `parse` method.
public final class IsoDates {

    /// Reads `yyyy-MM-dd` directly. Other text goes to [LocalDate#parse(CharSequence)].
    ///
    /// @param text Text
    /// @return Date
    /// @throws DateTimeParseException If the text is not a valid ISO date
    public static LocalDate localDate(String text) {
        try {
            var date = text.length() == DATE ? date(text) : null;
            if (date != null) {
                return date;
            }
        } catch (DateTimeException _) {
            // Not a valid date: LocalDate.parse gives the exception
        }
        return LocalDate.parse(text);
    }

    /// Reads `yyyy-MM-ddTHH:mm`, `yyyy-MM-ddTHH:mm:ss` and `yyyy-MM-ddTHH:mm:ss.f`, with 1 to 9 fraction digits,
    /// directly. Other text goes to [LocalDateTime#parse(CharSequence)].
    ///
    /// @param text Text
    /// @return Date and time
    /// @throws DateTimeParseException If the text is not a valid ISO date and time
    public static LocalDateTime localDateTime(String text) {
        try {
            var dateTime = dateTime(text, text.length());
            if (dateTime != null) {
                return dateTime;
            }
        } catch (DateTimeException _) {
            // Not a valid date or time: LocalDateTime.parse gives the exception
        }
        return LocalDateTime.parse(text);
    }

    /// Reads the forms of [#localDateTime(String)], followed by `Z`, `+HH:mm` or `-HH:mm`, directly. Other text goes to
    /// [OffsetDateTime#parse(CharSequence)].
    ///
    /// @param text Text
    /// @return Date and time with offset
    /// @throws DateTimeParseException If the text is not a valid ISO date and time with offset
    public static OffsetDateTime offsetDateTime(String text) {
        try {
            var offsetDateTime = offsetDateTime(text, text.length());
            if (offsetDateTime != null) {
                return offsetDateTime;
            }
        } catch (DateTimeException _) {
            // Not a valid date, time or offset: OffsetDateTime.parse gives the exception
        }
        return OffsetDateTime.parse(text);
    }

    private IsoDates() {}

    private static final int DATE = 10;

    private static final int MINUTES = 5;

    private static final int SECONDS = 8;

    private static final int OFFSET = 6;

    private static final int MAX_FRACTION = 9;

    private static OffsetDateTime offsetDateTime(String text, int length) {
        if (length > 0 && text.charAt(length - 1) == 'Z') {
            var dateTime = dateTime(text, length - 1);
            return dateTime == null ? null : OffsetDateTime.of(dateTime, ZoneOffset.UTC);
        }
        if (length < OFFSET || text.charAt(length - 3) != ':') {
            return null;
        }
        var sign = text.charAt(length - OFFSET);
        if (sign != '+' && sign != '-') {
            return null;
        }
        var hours = digits(text, length - 5, length - 3);
        var minutes = digits(text, length - 2, length);
        if (hours < 0 || minutes < 0) {
            return null;
        }
        var dateTime = dateTime(text, length - OFFSET);
        if (dateTime == null) {
            return null;
        }
        var offset =
                sign == '+' ? ZoneOffset.ofHoursMinutes(hours, minutes) : ZoneOffset.ofHoursMinutes(-hours, -minutes);
        return OffsetDateTime.of(dateTime, offset);
    }

    /// @return Date and time in `text` up to `end`, or null if it does not have one of the common forms
    private static LocalDateTime dateTime(String text, int end) {
        if (end < DATE + 1 + MINUTES || text.charAt(DATE) != 'T') {
            return null;
        }
        var date = date(text);
        var time = date == null ? null : time(text, DATE + 1, end);
        return time == null ? null : LocalDateTime.of(date, time);
    }

    /// @return Date at the start of `text`, or null if it does not have the form `yyyy-MM-dd`
    private static LocalDate date(String text) {
        if (text.charAt(4) != '-' || text.charAt(7) != '-') {
            return null;
        }
        var year = digits(text, 0, 4);
        var month = digits(text, 5, 7);
        var day = digits(text, 8, DATE);
        return year < 0 || month < 0 || day < 0 ? null : LocalDate.of(year, month, day);
    }

    /// @return Time in `text` from `from` to `end`, or null if it does not have the form `HH:mm`, `HH:mm:ss` or
    ///     `HH:mm:ss.f`
    private static LocalTime time(String text, int from, int end) {
        var length = end - from;
        if (length < MINUTES || text.charAt(from + 2) != ':') {
            return null;
        }
        var hour = digits(text, from, from + 2);
        var minute = digits(text, from + 3, from + MINUTES);
        if (hour < 0 || minute < 0) {
            return null;
        }
        if (length == MINUTES) {
            return LocalTime.of(hour, minute);
        }
        if (length < SECONDS || text.charAt(from + MINUTES) != ':') {
            return null;
        }
        var second = digits(text, from + 6, from + SECONDS);
        if (second < 0) {
            return null;
        }
        if (length == SECONDS) {
            return LocalTime.of(hour, minute, second);
        }
        var fraction = length - SECONDS - 1;
        if (text.charAt(from + SECONDS) != '.' || fraction < 1 || fraction > MAX_FRACTION) {
            return null;
        }
        var digits = digits(text, from + SECONDS + 1, end);
        if (digits < 0) {
            return null;
        }
        return LocalTime.of(hour, minute, second, digits * SCALE[fraction]);
    }

    /// Multipliers from a fraction with 1 to 9 digits to nanoseconds
    private static final int[] SCALE = {0, 100_000_000, 10_000_000, 1_000_000, 100_000, 10_000, 1_000, 100, 10, 1};

    /// @return The number in `text` from `from` to `to`, or -1 if a character is not a digit
    private static int digits(String text, int from, int to) {
        var value = 0;
        for (var i = from; i < to; i++) {
            var digit = text.charAt(i) - '0';
            if (digit < 0 || digit > 9) {
                return -1;
            }
            value = value * 10 + digit;
        }
        return value;
    }
}
