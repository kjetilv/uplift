package com.github.kjetilv.uplift.json.io;

import static java.nio.charset.StandardCharsets.UTF_8;

import module java.base;

import com.github.kjetilv.uplift.json.Sink;

public abstract sealed class AbstractBufferedSink implements Sink
        permits BufferedByteChannelSink, ChunkedTransferByteChannelSink {
    public static final int DEFAULT_BUFFER_SIZE = 8192;
    private final Charset charset;
    private final int bufferSize;
    private final boolean utf8;

    AbstractBufferedSink(Charset charset, int bufferSize) {
        this.bufferSize = bufferSize > 0 ? bufferSize : DEFAULT_BUFFER_SIZE;
        this.charset = charset == null ? UTF_8 : charset;
        this.utf8 = this.charset.equals(UTF_8);
    }

    /// Writes field names from a [shared cache][EncodedFields] when the charset is UTF-8
    @Override
    public final void acceptField(String field) {
        if (utf8) {
            write(EncodedFields.UTF_8_BYTES.get(field));
        } else {
            Sink.super.acceptField(field);
        }
    }

    @Override
    public final void accept(String string) {
        if (utf8 && writeShortAscii(string)) {
            return;
        }
        write(string.getBytes(charset));
    }

    boolean utf8() {
        return utf8;
    }

    int bufferSize() {
        return bufferSize;
    }

    /// Writes a short ASCII string straight into the buffer, without [String#getBytes(Charset)]. Called only for
    /// UTF-8. This version writes nothing.
    ///
    /// @param string String
    /// @return false if nothing was written, so the caller must write the string
    boolean writeShortAscii(String string) {
        return false;
    }

    /// Writes encoded bytes. The bytes may be shared, and must not be changed.
    ///
    /// @param bytes Bytes
    abstract void write(byte[] bytes);
}
