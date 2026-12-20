/// @jenesis.release 25
module uplift.json {
    requires uplift.util;
    requires uplift.hash;

    exports com.github.kjetilv.uplift.json;
    exports com.github.kjetilv.uplift.json.bytes;
    exports com.github.kjetilv.uplift.json.callbacks;
    exports com.github.kjetilv.uplift.json.events;
    exports com.github.kjetilv.uplift.json.rw;
    exports com.github.kjetilv.uplift.json.io to
            uplift.json.test;
}
