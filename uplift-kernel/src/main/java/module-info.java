/// @jenesis.bom openjavaformat:tool/pin-format.properties
/// @jenesis.release 25
module uplift.kernel {
    requires uplift.flogs;
    requires uplift.hash;
    requires uplift.util;

    exports com.github.kjetilv.uplift.kernel;
    exports com.github.kjetilv.uplift.kernel.io;
    exports com.github.kjetilv.uplift.kernel.aws;
}
