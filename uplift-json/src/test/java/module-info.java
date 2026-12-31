/// Test module
///
/// @jenesis.test
/// @jenesis.bom pin-test.properties
/// @jenesis.bom openjavaformat:tool/pin-format.properties
/// @jenesis.release 25
module uplift.json.test {
    requires java.compiler;
    requires java.net.http;
    requires uplift.flogs;
    requires uplift.hash;
    requires uplift.json;
    requires uplift.json.anno;
    requires org.junit.jupiter;
    requires org.junit.jupiter.api;
    requires org.assertj.core;

    opens com.github.kjetilv.uplift.json.test to
            org.junit.platform.commons;
    opens com.github.kjetilv.uplift.json.test.io to
            org.junit.platform.commons;
    opens com.github.kjetilv.uplift.json.test.rw to
            org.junit.platform.commons;
    opens com.github.kjetilv.uplift.json.test.events to
            org.junit.platform.commons;
    opens com.github.kjetilv.uplift.json.gen.test to
            org.junit.platform.commons;
    opens com.github.kjetilv.uplift.json.gen.test.tokens to
            org.junit.platform.commons;
    opens com.github.kjetilv.uplift.json.match.test to
            org.junit.platform.commons;
}
