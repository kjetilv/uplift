/// Test module
///
/// @jenesis.test
/// @jenesis.release 25
/// @jenesis.bom pin-test.properties
/// @jenesis.bom pin-jackson.properties
/// @jenesis.bom openjavaformat:tool/pin-format.properties
/// @jenesis.plugin uplift.json.gen
/// @jenesis.alias jmh.core org.openjdk.jmh/jmh-core
/// @jenesis.alias jmh.generator.annprocess org.openjdk.jmh/jmh-generator-annprocess
/// @jenesis.pin com.fasterxml.jackson.annotation 2.23
/// SHA-256/e5b60c3088e0887b290ff9226394354589a1dad583743944b7f5538661056b4c
/// @jenesis.pin com.fasterxml.jackson.core/jackson-annotations 2.23
/// SHA-256/e5b60c3088e0887b290ff9226394354589a1dad583743944b7f5538661056b4c
/// @jenesis.pin net.sf.jopt-simple/jopt-simple 5.0.4
/// SHA-256/df26cc58f235f477db07f753ba5a3ab243ebe5789d9f89ecf68dd62ea9a66c28
/// @jenesis.pin org.apache.commons/commons-math3 3.6.1
/// SHA-256/1e56d7b058d28b65abd256b8458e3885b674c1d588fa43cd7d1cbb9c7ef2b308
/// @jenesis.pin org.openjdk.jmh/jmh-core 1.37 SHA-256/dc0eaf2bbf0036a70b60798c785d6e03a9daf06b68b8edb0f1ba9eb3421baeb3
/// @jenesis.pin org.openjdk.jmh/jmh-generator-annprocess 1.37
/// SHA-256/6a5604b5b804e0daca1145df1077609321687734a8b49387e49f10557c186c77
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
