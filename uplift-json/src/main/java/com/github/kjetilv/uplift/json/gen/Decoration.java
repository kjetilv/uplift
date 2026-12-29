package com.github.kjetilv.uplift.json.gen;

import module java.base;

/// Decoration of generated sources, to discourage editing. Each line of the source is laid over a line of a canvas.
/// A canvas line is [#CANVAS_WIDTH] characters inside a block comment, [#WIDTH] characters in total.
///
/// Each line of code keeps its columns:
///
/// - Indentation of [#MIN_SEGMENT] columns or more becomes `/* <canvas> */ `.
/// - Space after the code becomes ` /* <canvas> */`, up to column [#WIDTH], if there are [#MIN_SEGMENT] columns or
///   more.
/// - An empty line becomes a full canvas line.
/// - A documentation comment line (`///`) is not changed, so that the documentation stays valid. It hides its line
///   of the canvas, as a long line of code does.
///
/// The source must not have text blocks, or comments and strings that span lines, other than `///` comments.
///
/// The canvas shows the title in [Glyphs], rotated 90 degrees clockwise: the top of each letter points right, and
/// the title reads downwards along the right side of the canvas. A pixel of a glyph is [#SCALE] lines high and
/// twice as many columns wide, as a character is about twice as high as it is wide. The title starts on the second
/// line, and repeats after the space of one letter while there are lines. A source with fewer lines shows a part of
/// it.
///
/// @param title Text on the canvas
/// @param fill Background character of the canvas
/// @param ink Character of the title
record Decoration(String title, char fill, char ink) {
    /// @param title Text on the canvas
    /// @return Decoration with the default characters
    static Decoration of(String title) {
        return new Decoration(title, '.', '#');
    }

    Decoration {
        Objects.requireNonNull(title, "title");
        requireCanvasCharacter(fill);
        requireCanvasCharacter(ink);
    }

    /// @param source Source
    /// @return Source laid over the canvas
    String overlay(String source) {
        var lines = source.lines().map(String::stripTrailing).toList();
        return IntStream.range(0, lines.size())
                        .mapToObj(row -> overlay(row, lines.get(row)))
                        .collect(Collectors.joining("\n"))
                + (source.endsWith("\n") ? "\n" : "");
    }

    /// @param row Line of the canvas
    /// @param line Line of code
    /// @return Line of code laid over the line of the canvas
    private String overlay(int row, String line) {
        if (isDocComment(line)) {
            return line;
        }
        if (line.isEmpty()) {
            return OPEN + canvas(row, OPEN.length(), WIDTH - CLOSE.length()) + CLOSE;
        }
        var start = line.length() - line.stripLeading().length();
        var end = line.length();
        var left = start >= MIN_SEGMENT
                ? OPEN + canvas(row, OPEN.length(), start - CLOSE.length() - 1) + CLOSE + " "
                : line.substring(0, start);
        var right = WIDTH - end >= MIN_SEGMENT
                ? " " + OPEN + canvas(row, end + 1 + OPEN.length(), WIDTH - CLOSE.length()) + CLOSE
                : "";
        return left + line.substring(start, end) + right;
    }

    /// @param row Line of the canvas
    /// @param from First column, inclusive
    /// @param to Last column, exclusive
    /// @return Canvas from one column to another
    private String canvas(int row, int from, int to) {
        return IntStream.range(from, to)
                .mapToObj(column -> String.valueOf(at(row, column)))
                .collect(Collectors.joining());
    }

    /// @param row Line of the canvas
    /// @param column Column of the line
    /// @return Canvas character at the position
    private char at(int row, int column) {
        return inTitle(row, column) ? ink : fill;
    }

    /// The title is rotated 90 degrees clockwise. Row `r` of the rotated glyph is column `r` of the glyph, and
    /// column `c` of the rotated glyph is row `HEIGHT - 1 - c` of the glyph. The title repeats, with the space of one
    /// letter between each repetition.
    ///
    /// @param row Line of the canvas
    /// @param column Column of the line
    /// @return True if the position is a pixel of the title
    private boolean inTitle(int row, int column) {
        var titleRow = row - TITLE_TOP;
        var titleColumn = column - TITLE_LEFT;
        if (titleRow < 0 || titleColumn < 0 || titleColumn >= TITLE_WIDTH) {
            return false;
        }
        var index = titleRow / GLYPH_LINES % (title.length() + 1);
        return index < title.length()
                && Glyphs.pixel(
                        title.charAt(index),
                        Glyphs.HEIGHT - 1 - titleColumn / PIXEL_WIDTH,
                        titleRow % GLYPH_LINES / PIXEL_HEIGHT);
    }
    /// Width of a decorated line
    static final int WIDTH = 120;
    private static final String DOC_COMMENT = "///";
    private static final String OPEN = "/* ";
    private static final String CLOSE = " */";
    /// Width of the canvas, inside the comment
    static final int CANVAS_WIDTH = WIDTH - OPEN.length() - CLOSE.length();
    /// Smallest number of columns for a comment with canvas: a comment and a space between it and the code
    private static final int MIN_SEGMENT = OPEN.length() + CLOSE.length() + 1;
    /// Size of a glyph pixel, in lines
    private static final int SCALE = 2;
    /// Lines of one pixel of the title
    private static final int PIXEL_HEIGHT = SCALE;
    /// Columns of one pixel of the title
    private static final int PIXEL_WIDTH = 2 * SCALE;
    /// Lines of one character of the title. A glyph includes the space to the next glyph
    private static final int GLYPH_LINES = Glyphs.WIDTH * PIXEL_HEIGHT;
    /// Columns of the title
    private static final int TITLE_WIDTH = Glyphs.HEIGHT * PIXEL_WIDTH;
    /// Line of the canvas where the title starts
    private static final int TITLE_TOP = 1;
    /// Column of the canvas where the title starts, with one column of space before the end of the canvas
    private static final int TITLE_LEFT = WIDTH - CLOSE.length() - 1 - TITLE_WIDTH;

    private static boolean isDocComment(String line) {
        return line.stripLeading().startsWith(DOC_COMMENT);
    }

    private static void requireCanvasCharacter(char character) {
        if (character < ' ' || character == '*' || character == '/') {
            throw new IllegalArgumentException("Not a canvas character: " + (int) character);
        }
    }
}
