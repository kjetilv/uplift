/// Test module
///
/// @jenesis.test
/// @jenesis.release 25
/// @jenesis.bom pin-test.properties
/// @jenesis.bom tools.jackson/jackson-bom 3.3.1
/// @jenesis.bom pin-jmh.properties
/// @jenesis.bom openjavaformat:tool/pin-format.properties
/// @jenesis.plugin uplift.json.gen
/// @jenesis.alias jmh.core org.openjdk.jmh/jmh-core
/// @jenesis.alias jmh.generator.annprocess org.openjdk.jmh/jmh-generator-annprocess
module uplift.json.jmh.test {
    requires com.fasterxml.jackson.annotation;
    requires jmh.core;
    requires org.junit.jupiter.api;
    requires org.assertj.core;
    requires tools.jackson.databind;
    requires uplift.hash;
    requires uplift.json;
    requires uplift.json.gen;
    requires uplift.json.mame;
    requires uplift.json.jmh;

    exports com.github.kjetilv.uplift.jmh.test;

    opens com.github.kjetilv.uplift.jmh.test to
            org.junit.platform.commons;
}
