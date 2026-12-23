/// Benchmarks for [flogs][com.github.kjetilv.uplift.flogs.Flogs]: formatting, the log call, and writing lines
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
module uplift.flogs.jmh {
    requires uplift.flogs;
    requires jmh.core;
    requires jmh.generator.annprocess;
    requires java.compiler;

    exports com.github.kjetilv.uplift.flogs.jmh;
    exports com.github.kjetilv.uplift.flogs.jmh.jmh_generated to
            jmh.core;
}
