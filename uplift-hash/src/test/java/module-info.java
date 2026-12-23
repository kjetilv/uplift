/// Test module
///
/// @jenesis.test
/// @jenesis.bom pin-test.properties
/// @jenesis.bom openjavaformat:tool/pin-format.properties
/// @jenesis.release 25
/// @jenesis.native uplift.hash
module uplift.hash.test {
    requires uplift.hash;
    requires org.junit.jupiter.api;
    requires uplift.util;

    opens com.github.kjetilv.uplift.hash.test to
            org.junit.platform.commons;
}
