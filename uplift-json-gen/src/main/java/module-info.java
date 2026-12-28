/// @jenesis.bom openjavaformat:tool/pin-format.properties
/// @jenesis.release 25
module uplift.json.gen {
    requires java.compiler;
    requires uplift.hash;
    requires uplift.json;
    requires uplift.json.anno;
    requires java.xml.crypto;
    requires jdk.jshell;

    exports com.github.kjetilv.uplift.json.gen;

    provides javax.annotation.processing.Processor with
            com.github.kjetilv.uplift.json.gen.JsonRecordProcessor;
}
