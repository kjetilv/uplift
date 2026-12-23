/// Test module
///
/// @jenesis.test
/// @jenesis.bom pin-test.properties
/// @jenesis.bom openjavaformat:tool/pin-format.properties
/// @jenesis.release 25
module uplift.json.test {
    requires uplift.json;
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
}
