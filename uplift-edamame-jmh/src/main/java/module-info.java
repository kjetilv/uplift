/// Benchmarks for [leaf hashing][com.github.kjetilv.uplift.edamame.LeafHasher]
///
/// @jenesis.plugin maven/org.openjdk.jmh/jmh-generator-annprocess
/// @jenesis.alias jmh.core org.openjdk.jmh/jmh-core
/// @jenesis.alias jmh.generator.annprocess org.openjdk.jmh/jmh-generator-annprocess
/// @jenesis.alias jopt.simple net.sf.jopt-simple/jopt-simple
/// @jenesis.alias commons.math3 org.apache.commons/commons-math3
/// @jenesis.bom pin-jmh.properties
/// @jenesis.bom openjavaformat:tool/pin-format.properties
/// @jenesis.release 25
/// @jenesis.native uplift.hash
/// @jenesis.pin plugin/maven/net.sf.jopt-simple/jopt-simple 5.0.4
/// SHA-256/df26cc58f235f477db07f753ba5a3ab243ebe5789d9f89ecf68dd62ea9a66c28
/// @jenesis.pin plugin/maven/org.apache.commons/commons-math3 3.6.1
/// SHA-256/1e56d7b058d28b65abd256b8458e3885b674c1d588fa43cd7d1cbb9c7ef2b308
/// @jenesis.pin plugin/maven/org.openjdk.jmh/jmh-core 1.37
/// SHA-256/dc0eaf2bbf0036a70b60798c785d6e03a9daf06b68b8edb0f1ba9eb3421baeb3
/// @jenesis.pin plugin/maven/org.openjdk.jmh/jmh-generator-annprocess 1.37
/// SHA-256/6a5604b5b804e0daca1145df1077609321687734a8b49387e49f10557c186c77
module uplift.edamame.jmh {
    requires uplift.edamame;
    requires uplift.hash;
    requires uplift.util;
    requires jmh.core;
    requires jmh.generator.annprocess;
    requires java.compiler;

    exports com.github.kjetilv.uplift.edamame.jmh;
    exports com.github.kjetilv.uplift.edamame.jmh.jmh_generated to
            jmh.core;
}
