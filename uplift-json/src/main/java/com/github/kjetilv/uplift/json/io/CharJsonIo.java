package com.github.kjetilv.uplift.json.io;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.BytesSource;
import com.github.kjetilv.uplift.json.JsonSession;
import com.github.kjetilv.uplift.json.Sinks;
import com.github.kjetilv.uplift.json.bytes.ByteBufferIntsBytesSource;

/// Reads JSON from a char array, and writes JSON into a char buffer.
///
/// A write starts at the position of the buffer, and moves the position to the end of the JSON. The JSON is
/// written to a [StringBuilder] first, and then copied into the buffer. If the JSON does not fit, the write
/// throws [BufferOverflowException], and the buffer does not change. To write into a part of a char array, use
/// [CharBuffer#wrap(char\[\], int, int)].
public final class CharJsonIo extends AbstractJsonIo<char[], CharBuffer> {
    public CharJsonIo() {
        this(null);
    }

    public CharJsonIo(JsonSession jsonSession) {
        super(jsonSession);
    }

    @Override
    public long write(Object object, CharBuffer charBuffer) {
        Objects.requireNonNull(charBuffer, "charBuffer");
        var stringBuilder = new StringBuilder();
        try (var sink = Sinks.string(stringBuilder)) {
            sink.write(object);
        }
        var length = stringBuilder.length();
        if (length > charBuffer.remaining()) {
            throw new BufferOverflowException();
        }
        if (charBuffer.hasArray()) {
            var position = charBuffer.position();
            stringBuilder.getChars(0, length, charBuffer.array(), charBuffer.arrayOffset() + position);
            charBuffer.position(position + length);
        } else {
            charBuffer.put(stringBuilder.toString());
        }
        return length;
    }

    @Override
    protected BytesSource bytesSource(char[] chars) {
        return ByteBufferIntsBytesSource.of(UTF_8.encode(CharBuffer.wrap(chars)));
    }
}
