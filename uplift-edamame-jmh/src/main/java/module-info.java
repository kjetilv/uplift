/// Benchmarks for [leaf hashing][com.github.kjetilv.uplift.edamame.LeafHasher]
///
/// @jenesis.plugin maven/org.openjdk.jmh/jmh-generator-annprocess
/// @jenesis.alias jmh.core org.openjdk.jmh/jmh-core
/// @jenesis.alias jmh.generator.annprocess org.openjdk.jmh/jmh-generator-annprocess
/// @jenesis.alias jopt.simple net.sf.jopt-simple/jopt-simple
/// @jenesis.alias commons.math3 org.apache.commons/commons-math3
/// @jenesis.bom pin-jmh.properties
/// @jenesis.bom plugin/pin-jmh.properties
/// @jenesis.bom openjavaformat:tool/pin-format.properties
/// @jenesis.release 25
/// @jenesis.native uplift.hash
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
