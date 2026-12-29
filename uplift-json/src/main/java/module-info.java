/// @jenesis.bom openjavaformat:tool/pin-format.properties
/// @jenesis.release 25
module uplift.json {
    requires uplift.util;
    requires uplift.hash;

    exports com.github.kjetilv.uplift.json;
    exports com.github.kjetilv.uplift.json.callbacks;
    exports com.github.kjetilv.uplift.json.io;
    exports com.github.kjetilv.uplift.json.io.csv to
            uplift.json.test,
            uplift.json.gen.test;
    exports com.github.kjetilv.uplift.json.io.objects to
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
}
