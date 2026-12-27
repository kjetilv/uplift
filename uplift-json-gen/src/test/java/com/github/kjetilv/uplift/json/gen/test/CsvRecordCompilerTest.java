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
                .contains("import com.github.kjetilv.uplift.json.rw.CsvRW;\n")
                .contains("import java.util.function.Consumer;\n")
                .contains("implements CsvRW<Row>")
                .contains("public static final CsvRW<Row> INSTANCE")
                .doesNotContain("JsonRW")
                .contains("objectWriter")
                .contains("callbacks(Consumer<Row> onDone)");
    }

    @Test
    void jsonOnlyImplementsJsonRW() {
        var rw = generatedRW( // language=java
                """
                public record Row(int id, String name, boolean active) {
                }
                """, "RowRW", JsonRecord.class);

        assertThat(rw)
                .contains("import com.github.kjetilv.uplift.json.rw.JsonRW;\n")
                .contains("implements JsonRW<Row>")
                .contains("public static final JsonRW<Row> INSTANCE")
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
                .contains("implements JsonRW<Row>, CsvRW<Row>")
                .contains("public static final RowRW INSTANCE")
                .contains("objectWriter")
                .contains("JsonRW.super.read(map, set);");
    }

    @Test
    void csvFactoryClass() {
        var rw = generatedRW( // language=java
                """
                @com.github.kjetilv.uplift.json.anno.CsvRecord(factoryClass = "Rows")
                public record Row(int id) {
                }
                """, "Rows");

        assertThat(rw).contains("public final class Rows implements CsvRW<Row>");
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
    void nestedRecord() {
        verifyCsvRoundTrip( // language=java
                """
                import com.github.kjetilv.uplift.json.anno.Field;

                public record Row(
                        int id,
                        Inner inner
                ) {
                    public record Inner(@Field("name") String name) {
                    }
                }
                """, "id,name\n42,Arthur", "id,name\n1729,Taxi");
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
    void listInNestedRecordIsRejected() {
        verifyCsvCompilationFails( // language=java
                """
                public record Row(int id, Inner inner) {

                    public record Inner(List<String> names) {
                    }
                }
                """, "@CsvRecord requires single values, `names` is a list");
    }

    @Test
    void sameColumnNameIsRejected() {
        verifyCsvCompilationFails( // language=java
                """
                public record Row(String name, Inner inner) {

                    public record Inner(String name) {
                    }
                }
                """, "@CsvRecord has more than one column named `name`");
    }

    @Test
    void recursiveRecordIsRejected() {
        verifyCsvCompilationFails( // language=java
                """
                public record Row(int id, Node node) {

                    public record Node(String name, Node next) {
                    }
                }
                """, "@CsvRecord cannot have `next`, its record type contains itself");
    }

    @Test
    void roundTripNested() {
        verifyCsvRoundTrip( // language=java
                """
                public record Row(int id, Person person, String note) {

                    public record Person(String name, Address address) {
                    }

                    public record Address(String street, Integer zip) {
                    }
                }
                """,
                "id,name,street,zip,note\n1,Arthur,Main St,1234,full\n",
                "id,name,street,zip,note\n2,,,,no person\n",
                "id,name,street,zip,note\n3,Ford,,,no address\n",
                "note,zip,name,id,street\nx,1234,Arthur,5,Main St\n");
    }

    @Test
    void roundTripText() {
        verifyCsvRoundTrip( // language=java
                """
                public record Row(int id, String name, boolean active) {
                }
                """,
                """
                id,name,active
                1,abc,true
                """,
                """
                id,name,active
                1,abc,true
                """,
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
