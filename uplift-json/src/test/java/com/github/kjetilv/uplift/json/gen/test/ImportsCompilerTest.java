package com.github.kjetilv.uplift.json.gen.test;

import static org.assertj.core.api.Assertions.assertThat;

import module java.base;

import org.junit.jupiter.api.Test;

/// Generated sources import the types they use. A type keeps its qualified name if its simple name conflicts with
/// another type.
@SuppressWarnings("ClassNameDiffersFromFileName")
class ImportsCompilerTest extends CompilerTestCase {
    @Test
    void importsTypes() {
        compiledWith( // language=java
                        """
                        public record Row(int id, List<String> tags, Map<String, Object> counts, int[] values) {
                        }
                        """)
                .readAndVerify("""
                    {"id": 1, "tags": ["a", "b"], "counts": {"x": 1}}
                    """);

        Stream.of("RowRW", "Row_Writer", "Row_Builder", "Row_Callbacks")
                .forEach(className -> assertNoQualifiedNames(generatedSource(className)));
        assertThat(generatedSource("Row_Builder"))
                .contains("import java.util.ArrayList;\n")
                .contains("import java.util.List;\n")
                .contains("import java.util.function.Supplier;\n")
                .contains("import java.util.Map;\n")
                .doesNotContain("import java.lang.")
                .contains("private List<String> tags;")
                .contains("private Map<String, Object> counts;")
                .contains("private static int[] toIntArray(List<Integer> list)");
    }

    @SuppressWarnings("EmptyClass")
    @Test
    void typesInPackageHideNothing() {
        compiledWith( // language=java
                        """
                        public record Row(java.lang.String name, java.util.List<java.lang.String> tags) {
                        }

                        class List {
                        }

                        class Supplier {
                        }

                        class Consumer {
                        }

                        class Callbacks {
                        }

                        class String {
                        }
                        """)
                .readAndVerify("""
                    {"name": "a", "tags": ["b", "c"]}
                    """);

        assertThat(generatedSource("Row_Builder"))
                .contains("implements java.util.function.Supplier<Row>")
                .contains("private java.lang.String name;")
                .contains("private java.util.List<java.lang.String> tags;")
                .contains("import java.util.ArrayList;\n")
                .doesNotContain("import java.util.List;")
                .doesNotContain("import java.util.function.Supplier;");
        assertThat(generatedSource("Row_Callbacks"))
                .contains("create(java.util.function.Consumer<Row> onDone)")
                .contains("create(com.github.kjetilv.uplift.json.Callbacks parent")
                .doesNotContain("import java.util.function.Consumer;")
                .doesNotContain("import com.github.kjetilv.uplift.json.Callbacks;");
    }

    @Test
    void sameNameInTwoPackages() {
        compiledWith( // language=java
                        """
                        public record Row(other.pkg.Month month, java.time.Month javaMonth) {
                        }
                        """, // language=java
                        """
                        package other.pkg;

                        public enum Month {
                            JAN,
                            FEB
                        }
                        """)
                .readAndVerify("""
                    {"month": "FEB", "javaMonth": "MARCH"}
                    """);

        assertThat(generatedSource("Row_Callbacks"))
                .contains("other.pkg.Month::valueOf")
                .contains("java.time.Month::valueOf")
                .doesNotContain("import other.pkg.Month;")
                .doesNotContain("import java.time.Month;");
    }

    @Test
    void sameNameAsUsedType() {
        compiledWith( // language=java
                        """
                        public record Row(other.pkg.Supplier supplier) {
                        }
                        """, // language=java
                        """
                        package other.pkg;

                        public enum Supplier {
                            ACME
                        }
                        """)
                .readAndVerify("""
                    {"supplier": "ACME"}
                    """);

        assertThat(generatedSource("Row_Builder"))
                .contains("implements java.util.function.Supplier<Row>")
                .contains("private other.pkg.Supplier supplier;")
                .doesNotContain("import other.pkg.Supplier;")
                .doesNotContain("import java.util.function.Supplier;");
    }

    @Test
    void sameNameAsJavaLangType() {
        compiledWith( // language=java
                        """
                        public record Row(other.pkg.Override override) {
                        }
                        """, // language=java
                        """
                        package other.pkg;

                        public enum Override {
                            ALWAYS
                        }
                        """)
                .readAndVerify("""
                    {"override": "ALWAYS"}
                    """);

        assertThat(generatedSource("Row_Builder"))
                .contains("@java.lang.Override")
                .contains("private other.pkg.Override override;")
                .doesNotContain("import other.pkg.Override;");
        assertThat(generatedSource("Row_Writer")).contains("@Override").doesNotContain("other.pkg");
    }

    @SuppressWarnings("EmptyClass")
    @Test
    void nestedTypeImportsOutermostType() {
        compiledWith( // language=java
                        """
                        public record Row(other.pkg.Outer.Inner inner, Thread.State state) {
                        }
                        """, // language=java
                        """
                        package other.pkg;

                        public class Outer {
                            public enum Inner {
                                X,
                                Y
                            }
                        }
                        """)
                .readAndVerify("""
                    {"inner": "Y", "state": "BLOCKED"}
                    """);

        var callbacks = generatedSource("Row_Callbacks");
        assertNoQualifiedNames(callbacks);
        assertThat(callbacks)
                .contains("import other.pkg.Outer;\n")
                .doesNotContain("import other.pkg.Outer.Inner;")
                .doesNotContain("import java.lang.")
                .contains("Outer.Inner::valueOf")
                .contains("Thread.State::valueOf");
    }

    @Test
    void importsInPackage() {
        compiledWith( // language=java
                        """
                        package imports.pkg;

                        public record Row(List<String> tags) {
                        }
                        """)
                .readAndVerify("""
                    {"tags": ["a"]}
                    """);

        var builder = generatedSource("Row_Builder");
        assertNoQualifiedNames(builder);
        assertThat(builder).startsWith("package imports.pkg;\n\nimport java.util.ArrayList;\n");
    }

    /// Only import declarations and the `@Generated` value have qualified names.
    private static void assertNoQualifiedNames(String source) {
        assertThat(source.lines()
                        .filter(line ->
                                !line.startsWith("import ") && !line.strip().startsWith("value = ")))
                .describedAs("Qualified names in %s", source)
                .noneMatch(line -> QUALIFIED.matcher(line).find());
    }

    private static final Pattern QUALIFIED = Pattern.compile("\\b(java|javax|com|other)\\.[a-z]");
}
