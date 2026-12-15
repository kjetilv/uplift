package com.github.kjetilv.uplift.json.gen.test;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.kjetilv.uplift.json.anno.CsvRecord;
import com.github.kjetilv.uplift.json.anno.JsonRecord;
import org.junit.jupiter.api.Test;

@SuppressWarnings("ClassNameDiffersFromFileName")
class CsvRecordCompilerTest extends CompilerTestCase {

    @Test
    void csvOnlyImplementsCsvRW() {
        var rw = generatedRW( // language=java
                """
                public record Row(int id, String name, boolean active) {
                }
                """, "RowRW", CsvRecord.class);

        assertThat(rw)
                .contains("implements com.github.kjetilv.uplift.json.rw.CsvRW<Row>")
                .contains("public static final com.github.kjetilv.uplift.json.rw.CsvRW<Row> INSTANCE")
                .doesNotContain("JsonRW")
                .contains("objectWriter")
                .doesNotContain("onDone");
    }

    @Test
    void jsonOnlyImplementsJsonRW() {
        var rw = generatedRW( // language=java
                """
                public record Row(int id, String name, boolean active) {
                }
                """, "RowRW", JsonRecord.class);

        assertThat(rw)
                .contains("implements com.github.kjetilv.uplift.json.rw.JsonRW<Row>")
                .contains("public static final com.github.kjetilv.uplift.json.rw.JsonRW<Row> INSTANCE")
                .doesNotContain("CsvRW");
    }

    @Test
    void bothImplementBoth() {
        var rw = generatedRW( // language=java
                """
                public record Row(int id, String name, boolean active) {
                }
                """, "RowRW", JsonRecord.class, CsvRecord.class);

        assertThat(rw)
                .contains("implements com.github.kjetilv.uplift.json.rw.JsonRW<Row>, "
                        + "com.github.kjetilv.uplift.json.rw.CsvRW<Row>")
                .contains("public static final RowRW INSTANCE")
                .contains("objectWriter");
    }

    @Test
    void csvFactoryClass() {
        var rw = generatedRW( // language=java
                """
                @com.github.kjetilv.uplift.json.anno.CsvRecord(factoryClass = "Rows")
                public record Row(int id) {
                }
                """, "Rows");

        assertThat(rw).contains("public final class Rows implements com.github.kjetilv.uplift.json.rw.CsvRW<Row>");
    }

    @Test
    void differentFactoryClassesAreRejected() {
        verifyCompilationFailsWith( // language=java
                """
                @com.github.kjetilv.uplift.json.anno.JsonRecord(factoryClass = "A")
                @com.github.kjetilv.uplift.json.anno.CsvRecord(factoryClass = "B")
                public record Row(int id) {
                }
                """, "different factory classes: A, B");
    }

    @Test
    void listIsRejected() {
        verifyCsvCompilationFails( // language=java
                """
                public record Row(int id, List<String> names) {
                }
                """, "@CsvRecord requires single values, `names` is a list");
    }

    @Test
    void arrayIsRejected() {
        verifyCsvCompilationFails( // language=java
                """
                public record Row(int id, int[] values) {
                }
                """, "`values` is an array");
    }

    @Test
    void nestedRecordIsRejected() {
        verifyCsvCompilationFails( // language=java
                """
                public record Row(int id, Inner inner) {

                    public record Inner(String name) {
                    }
                }
                """, "`inner` is a record");
    }

    @Test
    void mapIsRejected() {
        verifyCsvCompilationFails( // language=java
                """
                public record Row(int id, Map<String, Object> map) {
                }
                """, "`map` is a map");
    }
}
