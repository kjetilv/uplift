/// @jenesis.bom openjavaformat:tool/pin-format.properties
/// @jenesis.release 25
module uplift.json.mame {
    requires uplift.json;
    requires uplift.hash;
    requires uplift.util;
    requires uplift.edamame;

    exports com.github.kjetilv.uplift.json.mame;
    exports com.github.kjetilv.uplift.json.mame.impl to
            uplift.json.mame.test;
}
