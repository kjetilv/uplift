/// Test module
///
/// @jenesis.test
/// @jenesis.bom pin-test.properties
/// @jenesis.bom openjavaformat:tool/pin-format.properties
/// @jenesis.release 25
module uplift.flogs.test {
    requires java.logging;
    requires org.junit.jupiter.api;
    requires org.assertj.core;
    requires uplift.flogs;

    opens com.github.kjetilv.uplift.flogs.test to
            org.junit.platform.commons;
}
