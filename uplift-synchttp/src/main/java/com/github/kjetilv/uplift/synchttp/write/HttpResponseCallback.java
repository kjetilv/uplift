package com.github.kjetilv.uplift.synchttp.write;

import java.nio.ByteBuffer;
import java.nio.channels.ReadableByteChannel;
import java.nio.channels.WritableByteChannel;
import java.util.Map;
import java.util.function.Consumer;

public sealed interface HttpResponseCallback permits HttpResCallbackImpl {
    static HttpResponseCallback create(WritableByteChannel out, ByteBuffer buffer) {
        return create(out, buffer, false);
    }

    /// @param out             Connection
    /// @param buffer          Buffer for the status line and headers
    /// @param closeConnection True if the connection will be closed after the response. Adds `connection: close`,
    ///                        unless the handler sets a connection header.
    /// @return Callback
    static HttpResponseCallback create(WritableByteChannel out, ByteBuffer buffer, boolean closeConnection) {
        return new HttpResCallbackImpl(out, buffer, closeConnection);
    }

    /// Responds with a status and no body.
    ///
    /// @param status Status code
    default void just(int status) {
        status(status).nobody();
    }

    /// @return True if any part of the response has been written to the connection
    boolean committed();

    /// Called by the server after the handler returns. If the handler set a status, but did not declare a
    /// content length or complete the response, the response is sent with no body.
    ///
    /// @return True if the response is complete, and was written without failure
    boolean finish();

    /// @return True if the client closed the connection before the response was written. The rest of the response is
    ///         discarded, and [#finish()] returns false.
    boolean terminated();

    Headers status(int statusCode);

    interface Body {
        void body(byte[] bytes);

        void body(String content);

        void body(ReadableByteChannel channel);

        /// Gives the connection to the writer, after the headers. If the client closes the connection, the writer gets
        /// an
        /// [java.io.IOException]. An unchecked exception that the writer then throws is not passed on. The writer is
        /// not called if the client closed the connection before the headers were written.
        ///
        /// @param channelWriter Writes the body
        void channel(Consumer<WritableByteChannel> channelWriter);
    }

    interface Headers {
        default Headers header(String name, Object value) {
            return headers("%s: %s\r\n".formatted(name, value));
        }

        default Headers headers(Map<String, Object> headers) {
            headers.forEach(this::header);
            return this;
        }

        /// Gives the connection to the writer, after the headers. If the client closes the connection, the writer gets
        /// an
        /// [java.io.IOException]. An unchecked exception that the writer then throws is not passed on. The writer is
        /// not called if the client closed the connection before the headers were written.
        ///
        /// @param channelWriter Writes the body
        void channel(Consumer<WritableByteChannel> channelWriter);

        Body contentLength(long contentLength);

        Headers contentType(String contentType);

        Headers headers(String... literalHeaders);

        void nobody();
    }
}
