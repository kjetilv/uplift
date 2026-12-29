package com.github.kjetilv.uplift.json.gen.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.io.Token;
import com.github.kjetilv.uplift.json.io.csv.CsvTokens;

@SuppressWarnings("unused")
public interface Session {
    default Path generatedFilesDir() {
        return generatedFiles().stream()
                .map(Path::getParent)
                .distinct()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(this + ": No generated files"));
    }

    default boolean compilationFailed() {
        return compileError() != null;
    }

    default void readAndVerify(String json) {
        readAndVerify(json, this::read, this::write);
    }

    /// Also checks that each value in the input is written: a column that has a value in the input, and is
    /// written, must have a value in the written CSV. Without this check, a value that is lost when the input is
    /// read is not found, because the record read back from the written CSV loses it too.
    default void readAndVerifyCsv(String csv) {
        readAndVerify(csv, this::readCsv, this::writeCsv);
        var written = writeCsv(readCsv(csv));
        var writtenCells = cells(written);
        cells(csv).forEach((column, value) -> {
            if (value != null && writtenCells.containsKey(column)) {
                assertThat(writtenCells.get(column))
                        .describedAs("Value of `%s` lost: <%s> in %s, written: %s", column, value, csv, written)
                        .isNotNull();
            }
        });
    }

    /// Reads CSV, writes and reads JSON, then writes and reads CSV. All reads must give the same record.
    default void readAndVerifyCsvJson(String csv) {
        var object = readCsv(csv);
        assertThat(object).describedAs("Null parsed from: " + csv).isNotNull();
        var json = write(object);
        var fromJson = read(json);
        assertThat(fromJson)
                .describedAs(
                        "Read from JSON different from original: %s <> %s (original), JSON: %s", fromJson, object, json)
                .isEqualTo(object);
        var rewritten = writeCsv(fromJson);
        var fromCsv = readCsv(rewritten);
        assertThat(fromCsv)
                .describedAs(
                        "Read from CSV different from original: %s <> %s (original), CSV: %s",
                        fromCsv, object, rewritten)
                .isEqualTo(object);
    }

    Throwable compileError();

    Object read(String json);

    String write(Object object);

    /// @param csv CSV document with a header row and at most one data row
    /// @return The record, or null if there is no data row
    Object readCsv(String csv);

    /// @param object Record
    /// @return CSV document with a header row and one data row
    String writeCsv(Object object);

    Path generatedDir();

    Optional<Path> packageDir();

    List<Path> generatedFiles();

    Path generatedFile(Path path);

    Class<?> type();

    String generatedSource();

    /// @param csv CSV document with a header row and one data row
    /// @return Cells by column name, as strings. An empty cell is null, a quoted empty cell is an empty string
    private static Map<String, String> cells(String csv) {
        var tokens = CsvTokens.of(csv.getBytes(UTF_8), new Callbacks() {});
        var cells = new LinkedHashMap<String, String>();
        if (tokens.done()) {
            return cells;
        }
        String column = null;
        for (var token = tokens.next(false, false); token != Token.END_OBJECT; token = tokens.next(false, false)) {
            switch (token) {
                case Token.Field field -> column = field.value();
                case Token.Str str -> cells.put(column, str.value());
                case Token.Number number -> cells.put(column, number.number().toString());
                case Token.True _ -> cells.put(column, "true");
                case Token.False _ -> cells.put(column, "false");
                case Token.Null _ -> cells.put(column, null);
                default -> {}
            }
        }
        return cells;
    }

    private static void readAndVerify(String text, Function<String, Object> read, Function<Object, String> write) {
        var object = read.apply(text);
        var rewritten = write.apply(object);
        assertThat(rewritten)
                .describedAs("Nothing written for " + object)
                .isNotNull()
                .describedAs("Blank text written for " + object)
                .isNotBlank();
        var rereadObject = read.apply(rewritten);
        assertThat(rereadObject)
                .describedAs("Null parsed from: " + rewritten)
                .isNotNull()
                .describedAs("Re-read object different from original: %s <> %s (original)", rereadObject, object)
                .isEqualTo(object);
    }
}
