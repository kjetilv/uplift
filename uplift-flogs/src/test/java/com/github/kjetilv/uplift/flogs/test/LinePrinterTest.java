package com.github.kjetilv.uplift.flogs.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import module java.base;

import com.github.kjetilv.uplift.flogs.LinePrinter;
import org.junit.jupiter.api.Test;

/// Each line is written with its newline, as UTF-8, in one write call, and lines from threads do not mix.
class LinePrinterTest {
    @Test
    void writesLineAndNewlineInOneCall() {
        var out = new Writes();
        var printer = new LinePrinter(out);
        printer.accept("one");
        printer.accept("two");
        assertThat(out.writes).containsExactly("one\n", "two\n");
    }

    @Test
    void writesNullAndEmptyLines() {
        var out = new Writes();
        var printer = new LinePrinter(out);
        printer.accept(null);
        printer.accept("");
        assertThat(out.writes).containsExactly("null\n", "\n");
    }

    @Test
    void writesUtf8() {
        var out = new Writes();
        new LinePrinter(out).accept("blåbær 🧵");
        assertThat(out.writes).containsExactly("blåbær 🧵\n");
    }

    @Test
    void writesLinesOfAnyLength() {
        var out = new Writes();
        var printer = new LinePrinter(out);
        var lines = Stream.of(10, 1023, 1024, 5000, 65535, 65536, 200_000, 3)
                .map("x"::repeat)
                .toList();
        lines.forEach(printer);
        assertThat(out.writes)
                .containsExactlyElementsOf(
                        lines.stream().map(line -> line + "\n").toList());
    }

    @Test
    void encodesLongLinesInWindowsLikeGetBytes() {
        var trace = "\tat x.Y.z(Y.java:1)\n".repeat(200);
        Stream.of(
                        "x".repeat(1023),
                        "x".repeat(1024),
                        "x".repeat(1025),
                        "blåbær " + trace,
                        "🧵 " + trace,
                        "x".repeat(1023) + "🧵" + "x".repeat(1000),
                        "x".repeat(2047) + "🧵" + "x".repeat(1000),
                        "x".repeat(1500) + "\uD800",
                        "\uDC00" + "x".repeat(1500) + "\uD800x",
                        "€".repeat(30_000),
                        "🧵".repeat(40_000),
                        "x".repeat(70_000) + "å")
                .forEach(LinePrinterTest::assertWrittenLikeGetBytes);
    }

    @Test
    void encodesRandomTextLikeGetBytes() {
        var random = new Random(42);
        var alphabet = "abc \t\nåæøé€\uD83E\uDDF5\uD800\uDC00".toCharArray();
        IntStream.range(0, 500)
                .mapToObj(_ -> {
                    var chars = new char[random.nextInt(5000)];
                    for (var i = 0; i < chars.length; i++) {
                        chars[i] = alphabet[random.nextInt(alphabet.length)];
                    }
                    return new String(chars);
                })
                .forEach(LinePrinterTest::assertWrittenLikeGetBytes);
    }

    @Test
    void doesNotMixLinesFromThreads() throws Exception {
        var out = new ByteArrayOutputStream();
        var printer = new LinePrinter(out);
        try (var executor = Executors.newFixedThreadPool(8)) {
            var futures = IntStream.range(0, 8)
                    .mapToObj(thread -> executor.submit(() -> IntStream.range(0, 1000)
                            .forEach(i -> printer.accept(String.valueOf(thread).repeat(1 + i % 3000)))))
                    .toList();
            for (var future : futures) {
                future.get();
            }
        }
        var lines = out.toString(UTF_8).lines().toList();
        assertThat(lines).hasSize(8000);
        assertThat(lines).allMatch(line -> line.chars().distinct().count() == 1);
    }

    @Test
    void reportsFailedWrites() {
        var printer = new LinePrinter(new OutputStream() {
            @Override
            public void write(int b) throws IOException {
                throw new IOException("closed");
            }

            @Override
            public void write(byte[] b, int off, int len) throws IOException {
                throw new IOException("closed");
            }
        });
        assertThatThrownBy(() -> printer.accept("x"))
                .isInstanceOf(UncheckedIOException.class)
                .hasRootCauseMessage("closed");
    }

    private static void assertWrittenLikeGetBytes(String line) {
        var out = new ByteArrayOutputStream();
        var printer = new LinePrinter(out);
        printer.accept(line);
        printer.accept(line);
        var expected = (line + "\n").getBytes(UTF_8);
        assertThat(out.toByteArray()).isEqualTo(concat(expected, expected));
    }

    private static byte[] concat(byte[] first, byte[] second) {
        var bytes = Arrays.copyOf(first, first.length + second.length);
        System.arraycopy(second, 0, bytes, first.length, second.length);
        return bytes;
    }

    /// Records each write call as a string
    private static final class Writes extends OutputStream {
        private final List<String> writes = new ArrayList<>();

        @Override
        public void write(int b) {
            writes.add(new String(new byte[] {(byte) b}, UTF_8));
        }

        @Override
        public void write(byte[] b, int off, int len) {
            writes.add(new String(b, off, len, UTF_8));
        }
    }
}
