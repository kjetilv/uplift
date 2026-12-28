package com.github.kjetilv.uplift.jmh;

import module java.base;

import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.json.Json;
import com.github.kjetilv.uplift.json.ReadSession;
import com.github.kjetilv.uplift.json.mame.MemoizingJsonSessions;

/// Parses one large JSON file, as a plain parse or with a caching session, and prints the time and the heap
/// retained after the parse. Run it with decreasing `-Xmx` to find the peak heap that the parse needs.
///
/// Arguments: mode (`plain`, `K128` or `K256`), path of the JSON file
public final class MameFootprint {
    static void main(String[] args) throws IOException {
        var mode = args[0];
        var path = Path.of(args[1]);
        var before = used();
        var start = System.nanoTime();
        Object result;
        try (var in = new BufferedInputStream(Files.newInputStream(path), 1 << 16)) {
            result = switch (mode) {
                case "plain" -> Json.Io.streams().object(in);
                case "K128" -> parse(MemoizingJsonSessions.create(HashKind.K128), in);
                case "K256" -> parse(MemoizingJsonSessions.create(HashKind.K256), in);
                default -> throw new IllegalArgumentException("Unknown mode: " + mode);
            };
        }
        var millis = (System.nanoTime() - start) / 1_000_000;
        var retained = used() - before;
        IO.println(mode + " parse: " + millis + " ms, retained: " + retained / 1024 / 1024 + " MB, values: "
                + ((List<?>) result).size());
    }

    private MameFootprint() {}

    private static Object parse(ReadSession session, InputStream in) {
        var reference = new AtomicReference<>();
        Json.Io.streams().parse(in, session.callbacks(reference::set));
        return reference.get();
    }

    private static long used() {
        for (var i = 0; i < 4; i++) {
            System.gc();
        }
        var runtime = Runtime.getRuntime();
        return runtime.totalMemory() - runtime.freeMemory();
    }
}
