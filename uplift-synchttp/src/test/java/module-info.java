/// @jenesis.bom pin-test.properties
/// @jenesis.bom openjavaformat:tool/pin-format.properties
/// @jenesis.release 25
/// @jenesis.test
module uplift.synchttp.test {
    requires jdk.incubator.vector;
    requires java.net.http;
    requires uplift.synchttp;
    requires org.assertj.core;
    requires org.junit.jupiter.api;

    opens com.github.kjetilv.uplift.synchttp.test to
            org.junit.platform.commons;
    opens com.github.kjetilv.uplift.synchttp.test.read to
            org.junit.platform.commons;
    opens com.github.kjetilv.uplift.synchttp.test.write to
            org.junit.platform.commons;
}
