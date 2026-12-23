/// @jenesis.test
/// @jenesis.bom pin-test.properties
/// @jenesis.bom openjavaformat:tool/pin-format.properties
/// @jenesis.release 25
module uplift.lambda.test {
    requires java.net.http;
    requires org.junit.jupiter.api;
    requires org.assertj.core;
    requires uplift.flogs;
    requires uplift.util;
    requires uplift.lambda;
    requires uplift.json.gen;
    requires uplift.json;

    opens com.github.kjetilv.uplift.lambda.test to
            org.junit.platform.commons;
}
