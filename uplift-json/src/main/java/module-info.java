/// @jenesis.bom openjavaformat:tool/pin-format.properties
/// @jenesis.release 25
module uplift.json {
    requires static java.compiler;
    requires uplift.hash;
    requires uplift.json.anno;
    requires uplift.util;

    exports com.github.kjetilv.uplift.json;
    exports com.github.kjetilv.uplift.json.callbacks;
    exports com.github.kjetilv.uplift.json.gen to
            uplift.json.test;
    exports com.github.kjetilv.uplift.json.io;
    exports com.github.kjetilv.uplift.json.io.csv to
            uplift.json.test;
    exports com.github.kjetilv.uplift.json.io.objects to
            uplift.json.test,
            uplift.json.jmh,
            uplift.json.samplegen.test;
    exports com.github.kjetilv.uplift.json.io.pull to
            uplift.json.test,
            uplift.json.jmh,
            uplift.json.samplegen.test;
    exports com.github.kjetilv.uplift.json.io.sink to
            uplift.json.test;
    exports com.github.kjetilv.uplift.json.io.source to
            uplift.json.test,
            uplift.json.samplegen.test;
    exports com.github.kjetilv.uplift.json.io.common to
            uplift.json.test;
    exports com.github.kjetilv.uplift.json.match;
    exports com.github.kjetilv.uplift.json.runtime;
    exports com.github.kjetilv.uplift.json.runtime.impl to
            uplift.json.jmh,
            uplift.json.test;
    exports com.github.kjetilv.uplift.json.rw;
    exports com.github.kjetilv.uplift.json.rw.json to
            uplift.json.jmh,
            uplift.json.test;
    exports com.github.kjetilv.uplift.json.rw.csv to
            uplift.json.test;
    exports com.github.kjetilv.uplift.json.io.json to
            uplift.json.test;
    exports com.github.kjetilv.uplift.json.rw.records to
            uplift.json.jmh,
            uplift.json.test;

    provides javax.annotation.processing.Processor with
            com.github.kjetilv.uplift.json.gen.JsonRecordProcessor;
}
