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

    @Test
    void roundTripText() {
        verifyCsvRoundTrip( // language=java
                """
                public record Row(int id, String name, boolean active) {
                }
                """,
                "id,name,active\n1,abc,true\n",
                "id,name,active\n1,abc,true",
                "id,name,active\r\n1,abc,true\r\n",
                "name,active,id\nabc,false,-3\n",
                "id,name,active\n2,,true\n",
                "id,name,active\n3,\"\",true\n",
                "id,name,active\n4,01234,false\n",
                "id,name,active\n5,\"a, \"\"b\"\"\",true\n",
                "id,name,active\n6,\"two\nlines\",true\n",
                "id,name,active\n7,\"two\r\nlines\",true\n",
                "id,name,active\n8,æ€😀,true\n",
                "id,extra,name,active\n9,skipped,abc,true\n",
                "\uFEFFid,name,active\n10,abc,true\n",
                "id,name,active\n\n11,abc,true\n\n");
    }

    @Test
    void roundTripNumbers() {
        verifyCsvRoundTrip( // language=java
                """
                public record Row(long l, Integer i, Double d, BigDecimal b) {
                }
                """,
                "l,i,d,b\n1,2,3.5,4.25\n",
                "l,i,d,b\n-9223372036854775807,-2147483648,-0.5,-123.450\n",
                "l,i,d,b\n9223372036854775807,2147483647,1.0E10,12345678901234567890.123\n",
                "l,i,d,b\n007,+5,0,0.0\n",
                "l,i,d,b\n0,,,\n");
    }

    @Test
    void roundTripEnumAndChar() {
        verifyCsvRoundTrip( // language=java
                """
                public record Row(Kind kind, Character mark) {

                    public enum Kind {
                        PLAIN,
                        SPECIAL
                    }
                }
                """,
                "kind,mark\nPLAIN,x\n",
                "kind,mark\nSPECIAL,\",\"\n",
                "kind,mark\nSPECIAL,\"\"\"\"\n",
                "kind,mark\n,\n");
    }

    @Test
    void roundTripBetweenCsvAndJson() {
        verifyCsvJsonRoundTrip( // language=java
                """
                public record Row(int id, String name, Double amount, Boolean flag, Kind kind, Character mark) {

                    public enum Kind {
                        PLAIN,
                        SPECIAL
                    }
                }
                """,
                "id,name,amount,flag,kind,mark\n1,abc,12.5,true,PLAIN,x\n",
                "id,name,amount,flag,kind,mark\n2,,,,,\n",
                "id,name,amount,flag,kind,mark\n3,\"\",-0.25,false,SPECIAL,\"\"\"\"\n",
                "id,name,amount,flag,kind,mark\n4,\"a, \"\"b\"\"\nc\\d\",1.0E10,true,PLAIN,\",\"\n",
                "mark,kind,flag,amount,name,id\né,SPECIAL,false,0,æ€😀,5\n");
    }
}
