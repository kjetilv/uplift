package com.github.kjetilv.uplift.json.gen.test;

import static org.assertj.core.api.Assertions.assertThat;

import module java.base;

import com.github.kjetilv.uplift.json.gen.JsonRecordProcessor;
import org.junit.jupiter.api.Test;

/// Generated sources are laid over a canvas of comments, 120 characters wide, unless the processor option
/// [JsonRecordProcessor#DECORATE] is `false`.
@SuppressWarnings("ClassNameDiffersFromFileName")
class DecorationCompilerTest extends CompilerTestCase {
    @Test
    void decoratedByDefault() {
        compiledWith(ROW).readAndVerify("""
            {"id": 1, "tags": ["a"], "nest": {"name": "n"}}
            """);

        Stream.of("RowRW", "Row_Writer", "Row_Builder", "Row_Callbacks", "Row_Nest_Writer")
                .map(this::decoratedSource)
                .forEach(source -> {
                    var docLines =
                            source.lines().filter(line -> line.contains("///")).toList();
                    assertThat(docLines)
                            .describedAs("Documentation lines of %s", source)
                            .isNotEmpty()
                            .allSatisfy(
                                    line -> assertThat(line).startsWith("///").doesNotContain("/*"));
                    var lines =
                            source.lines().filter(line -> !line.contains("///")).toList();
                    assertThat(lines)
                            .describedAs("Lines of %s", source)
                            .allSatisfy(line -> assertThat(line.length() == WIDTH
                                            || line.length() > WIDTH - 7 && !line.endsWith(" */"))
                                    .describedAs("Width of `%s`", line)
                                    .isTrue())
                            .anySatisfy(line -> assertThat(line).matches("^/\\* [.#]{114} \\*/$"))
                            .anySatisfy(line -> assertThat(line).matches("^/\\* \\.+ \\*/ \\S.*"))
                            .anySatisfy(line -> assertThat(line).matches("^\\S.* /\\* [.#]+ \\*/$"));
                    assertThat(undecorated(source)).doesNotContain("/*");
                });
    }

    @Test
    void titleOnRightSide() {
        compiledWith(ROW);

        var lines = decoratedSource("RowRW").lines().toList();
        assertTitles(lines, 0, List.of(EMPTY_TITLE));
        assertTitles(lines, 1, R);
        assertTitles(lines, 17, List.of(scaledLine("..###...")));
        assertThat(lines)
                .describedAs("Documentation lines on the title")
                .anySatisfy(line -> assertThat(line).startsWith("///"));
        assertThat(lines)
                .allSatisfy(line -> assertThat(line.length() < TITLE_RIGHT
                                || line.substring(TITLE_RIGHT).equals(". */"))
                        .describedAs("Space after the title: `%s`", line)
                        .isTrue());
    }

    @Test
    void titleRepeats() {
        compiledWith( // language=java
                """
                public record R(
                        int a, int b, int c, int d, int e, int f, int g, int h, int i, int j, int k, int l, int m,
                        int n, int o, int p, int q, int r, int s, int t, int u, int v, int w, int x, int y, int z) {
                }
                """);

        var lines = decoratedSource("R_Builder").lines().toList();
        // `R_Builder` has 9 letters, and the space of one letter before it repeats
        var repeat = (9 + 1) * 16;
        assertThat(lines).hasSizeGreaterThan(repeat + 17);
        assertTitles(lines, 1, R);
        assertTitles(lines, repeat - 15, Collections.nCopies(16, EMPTY_TITLE));
        assertTitles(lines, repeat + 1, R);
    }

    @Test
    void sameCodeWhenDecorated() {
        compiledWithOptions(List.of(REPRODUCIBLE), ROW);
        var decorated = Stream.of("RowRW", "Row_Writer", "Row_Builder", "Row_Callbacks")
                .map(this::decoratedSource)
                .toList();

        compiledWithOptions(List.of(REPRODUCIBLE, "-A" + JsonRecordProcessor.DECORATE + "=false"), ROW);
        var plain = Stream.of("RowRW", "Row_Writer", "Row_Builder", "Row_Callbacks")
                .map(this::decoratedSource)
                .toList();

        assertThat(plain).allSatisfy(source -> assertThat(source).doesNotContain("/*"));
        assertThat(decorated.stream().map(CompilerTestCase::undecorated).toList())
                .isEqualTo(plain.stream()
                        .map(DecorationCompilerTest::withoutTrailingSpace)
                        .toList());
        assertThat(IntStream.range(0, plain.size()))
                .allSatisfy(i -> assertThat(decorated.get(i).lines().count())
                        .isEqualTo(plain.get(i).lines().count()));
    }

    private static final int WIDTH = 120;

    private static final int TITLE_RIGHT = WIDTH - 4;

    private static final int TITLE_LEFT = TITLE_RIGHT - 32;

    private static final String EMPTY_TITLE = ".".repeat(32);

    /// `R`, rotated 90 degrees clockwise. Each line is a column of the glyph, the top of the glyph to the right. Each
    /// pixel is 2 lines high and 4 columns wide. The last two columns of the glyph are the space before the next letter
    private static final List<String> R = scaled("""
        .#######
        .#######
        ....#..#
        ...##..#
        .#######
        .##..##.
        ........
        ........
        """.lines());
    private static final String REPRODUCIBLE = "-A" + JsonRecordProcessor.REPRODUCIBLE + "=true";
    // language=java
    private static final String ROW = """
        package decoration.pkg;

        public record Row(int id, List<String> tags, Nest nest) {

            public record Nest(String name, int[] values) {
            }
        }
        """;

    /// Check the title columns of lines. Documentation comment lines hide the canvas, and are not checked.
    ///
    /// @param lines Lines of a decorated source
    /// @param from First line to check
    /// @param expected Expected title columns, one per line from the first line
    private static void assertTitles(List<String> lines, int from, List<String> expected) {
        assertThat(IntStream.range(0, expected.size())).allSatisfy(i -> {
            var line = lines.get(from + i);
            if (!line.startsWith("///")) {
                assertThat(title(line))
                        .describedAs("Title on line %d: `%s`", from + i, line)
                        .isEqualTo(expected.get(i));
            }
        });
    }

    /// @param line Line of a decorated source
    /// @return Columns of the title
    private static String title(String line) {
        return line.substring(TITLE_LEFT, TITLE_RIGHT);
    }

    /// @param pixels Rotated glyph, one line per pixel, `#` for a set pixel
    /// @return Canvas lines: each pixel 2 lines high and 4 columns wide
    private static List<String> scaled(Stream<String> pixels) {
        return pixels.map(DecorationCompilerTest::scaledLine)
                .flatMap(line -> Stream.of(line, line))
                .toList();
    }

    private static String scaledLine(String pixels) {
        return pixels.chars()
                .mapToObj(pixel -> String.valueOf((char) pixel).repeat(4))
                .collect(Collectors.joining());
    }

    private static String withoutTrailingSpace(String source) {
        return source.lines().map(String::stripTrailing).collect(Collectors.joining("\n"))
                + (source.endsWith("\n") ? "\n" : "");
    }
}
