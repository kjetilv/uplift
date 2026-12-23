/// @jenesis.bom pin-test.properties
/// @jenesis.bom openjavaformat:tool/pin-format.properties
/// @jenesis.release 25
/// @jenesis.test
module uplift.kernel.test {
    requires org.junit.jupiter.api;
    requires org.assertj.core;
    requires uplift.util;
    requires uplift.kernel;

    opens com.github.kjetilv.uplift.kernel.test.util to
            org.junit.platform.commons;
    opens com.github.kjetilv.uplift.kernel.test.aws to
            org.junit.platform.commons;
}
