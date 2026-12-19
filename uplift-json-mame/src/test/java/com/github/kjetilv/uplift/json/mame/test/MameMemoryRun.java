package com.github.kjetilv.uplift.json.mame.test;

import static com.github.kjetilv.uplift.hash.HashKind.K128;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.JsonIo;
import com.github.kjetilv.uplift.json.JsonIos;
import com.github.kjetilv.uplift.json.mame.MemoizingJsonSessions;

/// Parses JSON files, or JSONL files, with one caching session, and prints memory use before and after.
/// This is a program to run by hand, not a test.
///
/// Arguments: paths of the files to parse
@SuppressWarnings("JavaPrintToLogpoint")
public final class MameMemoryRun {
    static void main(String[] args) {
        var list = Collections.synchronizedList(new ArrayList<>());
        IO.println("Before go: " + Mem.create());
        var goStart = Instant.now();
        var callbacks = new AtomicReference<>(MemoizingJsonSessions.create(K128).callbacks(list::add));
        if (Arrays.stream(args).anyMatch(arg -> arg.endsWith(".jsonl"))) {
            lines(args).forEach(line -> JsonIos.strings().parse(line, callbacks.get()));
        } else {
            Arrays.stream(args).forEach(arg -> parse(JsonIos.ioStreams(), Path.of(arg), callbacks.get()));
        }
        var putTime = Duration.between(goStart, Instant.now()).toMillis();
        IO.println("After put (" + putTime + "ms): " + Mem.create());
        System.gc();
        IO.println(list.size());
        IO.println("After parse: " + Mem.create());
        var gcStart = Instant.now();
        callbacks.set(null);
        System.gc();
        var gcTime = Duration.between(gcStart, Instant.now()).toMillis();
        IO.println("After GC (" + gcTime + "ms): " + Mem.create());
    }

    private MameMemoryRun() {}

    private static void parse(JsonIo<InputStream, ?> json, Path path, Callbacks callbacks) {
        try (InputStream inputStream = new BufferedInputStream(Files.newInputStream(path))) {
            json.parse(inputStream, callbacks);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Stream<String> lines(String[] args) {
        var paths = Arrays.stream(args)
                .parallel()
                .map(Path::of)
                .filter(Files::isRegularFile)
                .toList();
        return paths.stream().flatMap(path -> {
            try {
                return Files.lines(path);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }
}
