/// @jenesis.test
/// @jenesis.bom pin-test.properties
/// @jenesis.bom openjavaformat:tool/pin-format.properties
module uplift.json.match.test {
    requires org.junit.jupiter.api;
    requires uplift.json;
    requires uplift.json.match;
    requires org.assertj.core;
    requires java.naming;

    opens com.github.kjetilv.uplift.json.match.test to
            org.junit.platform.commons;
}
