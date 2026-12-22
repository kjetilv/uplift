package com.github.kjetilv.uplift.json.io.common;

import module java.base;

/// Copies text into a [CharBuffer], for the writers that take a char buffer as output.
public final class CharBuffers {

    /// Copies all chars of the builder into the buffer, from its position, and moves the position. If the chars do
    /// not fit, nothing is copied.
    ///
    /// @param stringBuilder Text to copy
    /// @param charBuffer    Output
    /// @return Number of chars copied
    /// @throws BufferOverflowException If the text is longer than [CharBuffer#remaining()]
    public static long putInto(StringBuilder stringBuilder, CharBuffer charBuffer) {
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

    private CharBuffers() {}
}
