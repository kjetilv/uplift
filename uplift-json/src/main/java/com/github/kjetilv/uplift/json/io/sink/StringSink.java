package com.github.kjetilv.uplift.json.io.sink;

import module java.base;

public final class StringSink extends AbstractSink {

    private final StringBuilder sb;

    public StringSink(StringBuilder sb) {
        Objects.requireNonNull(sb, "sb");
        this.sb = sb;
    }

    @Override
    public void accept(long value) {
        sb.append(value);
    }

    @Override
    public void accept(char c) {
        sb.append(c);
    }

    @Override
    public Mark mark() {
        var length = sb.length();
        return () -> length != sb.length();
    }

    @Override
    public void acceptEscaped(String string) {
        JsonStrings.escape(string, sb);
    }

    @Override
    public void acceptQuoted(String string) {
        JsonStrings.escape(string, sb.append('"')).append('"');
    }

    @Override
    public void acceptField(String field) {
        sb.append(FIELDS.get(field));
    }

    /// Appends the cell without a copy. Runs between quotes are appended as they are.
    @Override
    public void acceptCsv(String value, char separator) {
        if (value.isEmpty()) {
            sb.append("\"\"");
        } else if (AbstractSink.csvQuoted(value, separator)) {
            sb.append('"');
            var start = 0;
            for (var quote = value.indexOf('"'); quote >= 0; quote = value.indexOf('"', start)) {
                sb.append(value, start, quote + 1).append('"');
                start = quote + 1;
            }
            sb.append(value, start, value.length()).append('"');
        } else {
            sb.append(value);
        }
    }

    @Override
    public void accept(String string) {
        sb.append(string);
    }

    @Override
    public long length() {
        return sb.length();
    }

    public StringBuilder sb() {
        return sb;
    }

    private static final EncodedFields<String> FIELDS = new EncodedFields<>(Function.identity());

    @Override
    public int hashCode() {
        return Objects.hash(sb);
    }

    @Override
    public boolean equals(Object obj) {
        if (obj == this) return true;
        if (obj == null || obj.getClass() != this.getClass()) return false;
        var that = (StringSink) obj;
        return Objects.equals(this.sb, that.sb);
    }

    @Override
    public String toString() {
        return "StringSink[sb=" + sb + ']';
    }
}
