/// @jenesis.release 25
module uplift.json.gen {
    requires java.compiler;
    requires uplift.hash;
    requires uplift.json;
    requires uplift.json.anno;

    exports com.github.kjetilv.uplift.json.gen;
    exports com.github.kjetilv.uplift.json.gen.tokens;

    provides javax.annotation.processing.Processor with
            com.github.kjetilv.uplift.json.gen.JsonRecordProcessor;
}
