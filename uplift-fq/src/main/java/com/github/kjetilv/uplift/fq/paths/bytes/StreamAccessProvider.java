package com.github.kjetilv.uplift.fq.paths.bytes;

import static com.github.kjetilv.uplift.util.GzipUtils.gzipFile;
import static com.github.kjetilv.uplift.util.GzipUtils.incompleteGZipHeader;
import static com.github.kjetilv.uplift.util.GzipUtils.unzip;
import static com.github.kjetilv.uplift.util.GzipUtils.zip;
import static com.github.kjetilv.uplift.util.SafeFiles.fileInputStream;
import static com.github.kjetilv.uplift.util.SafeFiles.newFileOutputStream;
import static com.github.kjetilv.uplift.util.SafeFiles.sizeOf;

import module java.base;

import com.github.kjetilv.uplift.fq.AccessProvider;
import com.github.kjetilv.uplift.fq.paths.Reader;
import com.github.kjetilv.uplift.fq.paths.Writer;
import com.github.kjetilv.uplift.util.Sleeper;

public final class StreamAccessProvider implements AccessProvider<Path, byte[]> {
    private final boolean gzipped;
    private final BiConsumer<Path, Duration> onMax;

    public StreamAccessProvider(boolean gzipped, BiConsumer<Path, Duration> onMax) {
        this.gzipped = gzipped;
        this.onMax = onMax;
    }

    @Override
    public Reader<byte[]> reader(Path source) {
        return new StreamReader(source, inputStream(source));
    }

    @Override
    public Writer<byte[]> writer(Path source) {
        return new StreamWriter(newBufferedWriter(source), (byte) '\n');
    }

    private OutputStream newBufferedWriter(Path path) {
        var gzipFile = gzipFile(path, gzipped);
        var out = newFileOutputStream(gzipFile);
        return gzipped ? zip(path, out) : out;
    }

    private InputStream inputStream(Path path) {
        return gzipped ? gzipInputStream(path) : fileInputStream(path);
    }

    private GZIPInputStream gzipInputStream(Path path) {
        var in = fileInputStream(gzipFile(path, true));
        var sleeper = Sleeper.deferredThen(
                () -> "Unzip " + path.getFileName(),
                onMax == null ? null : (Sleeper.State state) -> onMax.accept(path, state.duration()));
        while (sizeOf(path) <= GZIP_HEADER_SIZE) {
            sleeper.get().sleep();
        }
        while (true) {
            try {
                return unzip(path, in);
            } catch (Exception e) {
                if (incompleteGZipHeader(e)) {
                    sleeper.get().sleep();
                } else {
                    throw new IllegalStateException("Failed to unzip " + path, e);
                }
            }
        }
    }

    private static final int GZIP_HEADER_SIZE = 10;
}
