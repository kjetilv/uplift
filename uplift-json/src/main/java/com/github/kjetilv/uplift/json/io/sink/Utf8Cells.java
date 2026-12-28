package com.github.kjetilv.uplift.json.io.sink;

import module java.base;

/// Encodes ranges of strings as UTF-8 into the buffer of a sink. The chars are copied in chunks with
/// [String#getChars(int, int, char\[\], int)], and encoded with the JDK encoder, which has a fast path for
/// arrays. The buffer of the sink must therefore have an array. A surrogate without its pair becomes `?`, as with
/// [String#getBytes(Charset)].
///
/// The encoder and the chunk are reused, so that a cell allocates nothing.
final class Utf8Cells implements AbstractSink.Encoder {
    private final Output output;
    private final CharsetEncoder encoder = StandardCharsets.UTF_8
            .newEncoder()
            .onMalformedInput(CodingErrorAction.REPLACE)
            .onUnmappableCharacter(CodingErrorAction.REPLACE);
    private final char[] chars = new char[CHUNK_LENGTH];
    private final CharBuffer in = CharBuffer.wrap(chars);

    Utf8Cells(Output output) {
        this.output = Objects.requireNonNull(output, "output");
    }

    @Override
    public void encode(String string, int from, int to) {
        var next = from;
        while (next < to) {
            var count = Math.min(chars.length, to - next);
            if (next + count < to && Character.isHighSurrogate(string.charAt(next + count - 1))) {
                count--; // Keep a surrogate pair in one chunk
            }
            string.getChars(next, next + count, chars, 0);
            in.clear().limit(count);
            while (in.hasRemaining()) {
                output.encode(encoder, in);
                if (in.hasRemaining()) {
                    output.flush();
                }
            }
            encoder.reset();
            next += count;
        }
    }

    /// Number of chars to encode at a time. Larger than most cells, and small enough for short documents
    private static final int CHUNK_LENGTH = 512;

    /// The buffer of a sink. An empty buffer must have room for the longest UTF-8 character, which is four bytes.
    interface Output {
        /// Encodes as many chars as the buffer has room for
        ///
        /// @param encoder Encoder
        /// @param in      Chars
        void encode(CharsetEncoder encoder, CharBuffer in);

        /// Empties the buffer
        void flush();
    }
}
