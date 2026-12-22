package com.github.kjetilv.uplift.json.gen.test;

import static org.assertj.core.api.Assertions.assertThat;

import module java.base;

import com.github.kjetilv.uplift.json.gen.JsonRecordProcessor;
import org.junit.jupiter.api.Test;

/// Generated sources carry a timestamp and a user name only if the processor option
/// [JsonRecordProcessor#REPRODUCIBLE] is `false`.
@SuppressWarnings("ClassNameDiffersFromFileName")
class ProvenanceCompilerTest extends CompilerTestCase {
    @Test
    void reproducibleByDefault() {
        compiledWith(ROW);

        assertThat(generatedSource("Row_Builder"))
                .contains("/// Generated using uplift\n")
                .doesNotContain("Generated at")
                .doesNotContain("date = ");
    }

    @Test
    void provenanceWhenNotReproducible() {
        compiledWithOptions(List.of("-A" + JsonRecordProcessor.REPRODUCIBLE + "=false"), ROW);

        assertThat(generatedSource("Row_Builder"))
                .containsPattern("/// Generated at \\S+ by .+ using uplift\n")
                .contains("date = ");
    }

    // language=java
    private static final String ROW = """
        public record Row(int id) {
        }
        """;
}
