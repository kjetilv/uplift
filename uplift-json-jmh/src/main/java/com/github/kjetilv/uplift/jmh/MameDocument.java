package com.github.kjetilv.uplift.jmh;

import module java.base;

/// One large JSON document for json-mame measurements: lines of the ISO deliverables data set, joined into
/// one array. The data has much repetition inside the document.
final class MameDocument {

    /// @param lines Number of lines to use, at most
    /// @return The document as UTF-8 bytes
    static byte[] bytes(int lines) {
        try (
            var in = Objects.requireNonNull(
                Thread.currentThread().getContextClassLoader().getResourceAsStream(RESOURCE),
                RESOURCE
            );
            var reader = new BufferedReader(new InputStreamReader(new GZIPInputStream(in), StandardCharsets.UTF_8))
        ) {
            return reader.lines()
                .limit(lines)
                .collect(Collectors.joining(",\n", "[\n", "\n]\n"))
                .getBytes(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private MameDocument() {
    }

    private static final String RESOURCE = "iso_deliverables_metadata.jsonl.gz";
}
