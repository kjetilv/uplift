/// @jenesis.plugin uplift.json.gen
/// @jenesis.plugin maven/org.openjdk.jmh/jmh-generator-annprocess
/// @jenesis.alias jmh.core org.openjdk.jmh/jmh-core
/// @jenesis.alias jmh.generator.annprocess org.openjdk.jmh/jmh-generator-annprocess
/// @jenesis.alias jopt.simple net.sf.jopt-simple/jopt-simple
/// @jenesis.alias commons.math3 org.apache.commons/commons-math3
/// @jenesis.alias org.apache.commons.csv org.apache.commons/commons-csv
/// @jenesis.bom pin-jmh.properties
/// @jenesis.bom plugin/pin-jmh.properties
/// @jenesis.bom tools.jackson/jackson-bom 3.3.1
/// @jenesis.bom openjavaformat:tool/pin-format.properties
/// @jenesis.release 25
/// @jenesis.pin org.apache.commons/commons-csv 1.14.1
module uplift.json.jmh {
    requires java.net.http;
    requires uplift.json.gen;
    requires tools.jackson.core;
    requires tools.jackson.databind;
    requires tools.jackson.dataformat.csv;
    requires org.apache.commons.csv;
    requires uplift.json.anno;
    requires uplift.json.mame;
    requires uplift.edamame;
    requires uplift.json;
    requires uplift.hash;
    requires uplift.util;
    requires jmh.core;
    requires jmh.generator.annprocess;
    requires java.compiler;
    requires jdk.incubator.vector;

    exports com.github.kjetilv.uplift.jmh;
    exports com.github.kjetilv.uplift.jmh.jmh_generated to
            jmh.core;

    opens com.github.kjetilv.uplift.jmh to
            tools.jackson.databind;
}
