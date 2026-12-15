package com.github.kjetilv.uplift.json.gen.test;

import static org.assertj.core.api.Assertions.assertThat;

import module java.base;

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

    default void readAndVerifyCsv(String csv) {
        readAndVerify(csv, this::readCsv, this::writeCsv);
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
}
