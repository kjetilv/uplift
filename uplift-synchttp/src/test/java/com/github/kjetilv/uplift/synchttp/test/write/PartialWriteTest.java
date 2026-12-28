package com.github.kjetilv.uplift.synchttp.test.write;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import module java.base;

import com.github.kjetilv.uplift.synchttp.rere.HttpRes;
import com.github.kjetilv.uplift.synchttp.write.HttpResWriter;
import com.github.kjetilv.uplift.synchttp.write.HttpResponseCallback;
import org.junit.jupiter.api.Test;

/// Tests for connections that accept only a part of each write, and for connections that fail during the response.
/// Each test uses a channel with gathering writes, as the server has, and one without.
class PartialWriteTest {
    @Test
    void responsesAreComplete() {
        for (var max : List.of(1, 7, 100, 5000)) {
            for (var size : List.of(1, 100, 8192, 50_000)) {
                var body = body(size);
                var expected = concat("HTTP/1.1 200 OK\r\ncontent-length: " + size + "\r\n\r\n", body);
                for (var out : channels(max, Integer.MAX_VALUE, null)) {
                    var callback = callback(out);
                    callback.status(200).contentLength(size).body(body);
                    assertThat(callback.finish()).isTrue();
                    assertThat(callback.terminated()).isFalse();
                    assertThat(out.bytes()).isEqualTo(expected);
                }
                for (var out : channels(max, Integer.MAX_VALUE, null)) {
                    var callback = callback(out);
                    callback.status(200).contentLength(size).body(source(body));
                    assertThat(callback.finish()).isTrue();
                    assertThat(out.bytes()).isEqualTo(expected);
                }
                for (var out : channels(max, Integer.MAX_VALUE, null)) {
                    new HttpResWriter(out).write(new HttpRes(200, size, List.of(), source(body)));
                    assertThat(out.bytes()).isEqualTo(expected);
                }
            }
        }
    }

    /// The limits stop the connection in the headers, and in the body
    @Test
    void connectionClosedByClientIsNotFinished() {
        var body = body(50_000);
        for (var limit : List.of(0, 10, 300)) {
            for (var out : channels(10, limit, new IOException("Broken pipe"))) {
                var callback = callback(out);
                callback.status(200).contentLength(body.length).body(body);
                assertThat(callback.finish()).isFalse();
                assertThat(callback.terminated()).isTrue();
                assertThat(out.failures).isOne();
            }
            for (var out : channels(10, limit, new IOException("Broken pipe"))) {
                var callback = callback(out);
                callback.status(200).contentLength(body.length).body(source(body));
                assertThat(callback.finish()).isFalse();
                assertThat(callback.terminated()).isTrue();
                assertThat(out.failures).isOne();
            }
        }
    }

    /// The handler gets the exception and fails, but the failure does not leave the callback
    @Test
    void connectionClosedByClientStopsChannelWriter() {
        for (var out : channels(10, 300, new IOException("Broken pipe"))) {
            var callback = callback(out);
            var stopped = new AtomicBoolean();
            callback.status(200).contentLength(1000).channel(channel -> {
                try {
                    writeAll(channel, body(1000));
                } catch (UncheckedIOException e) {
                    stopped.set(true);
                    throw e;
                }
            });
            assertThat(stopped).isTrue();
            assertThat(callback.finish()).isFalse();
            assertThat(callback.terminated()).isTrue();
        }
    }

    @Test
    void channelWriterIsNotCalledWhenHeadersFail() {
        for (var out : channels(10, 10, new IOException("Broken pipe"))) {
            var callback = callback(out);
            callback.status(200).contentLength(1000).channel(_ -> {
                throw new AssertionError("Connection is closed");
            });
            assertThat(callback.finish()).isFalse();
            assertThat(callback.terminated()).isTrue();
            assertThat(out.failures).isOne();
        }
    }

    /// A broken connection to another server is a failure in the handler
    @Test
    void otherFailuresInChannelWriterArePassedOn() {
        for (var out : channels(10, Integer.MAX_VALUE, null)) {
            var callback = callback(out);
            var failure = new UncheckedIOException(new IOException("Broken pipe"));
            assertThatThrownBy(() -> callback.status(200).contentLength(1000).channel(_ -> {
                        throw failure;
                    }))
                    .isSameAs(failure);
            assertThat(callback.finish()).isFalse();
            assertThat(callback.terminated()).isFalse();
        }
    }

    @Test
    void closedChannelIsTheCause() {
        for (var out : channels(10, 300, new ClosedChannelException())) {
            var callback = callback(out);
            assertThatThrownBy(() -> callback.status(200).contentLength(1000).body(body(1000)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasCauseInstanceOf(ClosedChannelException.class);
            assertThat(callback.finish()).isFalse();
            assertThat(callback.terminated()).isFalse();
        }
    }

    private static HttpResponseCallback callback(WritableByteChannel out) {
        return HttpResponseCallback.create(out, ByteBuffer.allocate(8192));
    }

    private static List<SlowChannel> channels(int max, int limit, IOException failure) {
        return List.of(new SlowChannel(max, limit, failure), new GatheringSlowChannel(max, limit, failure));
    }

    private static void writeAll(WritableByteChannel channel, byte[] body) {
        var source = ByteBuffer.wrap(body);
        try {
            while (source.hasRemaining()) {
                channel.write(source);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static byte[] body(int size) {
        var bytes = new byte[size];
        new Random(size).nextBytes(bytes);
        return bytes;
    }

    private static ReadableByteChannel source(byte[] body) {
        return Channels.newChannel(new ByteArrayInputStream(body));
    }

    private static byte[] concat(String head, byte[] body) {
        var out = new ByteArrayOutputStream();
        out.writeBytes(head.getBytes(ISO_8859_1));
        out.writeBytes(body);
        return out.toByteArray();
    }

    /// Accepts at most `max` bytes in each write, and none in every third write. Fails after `limit` bytes.
    private static class SlowChannel implements WritableByteChannel {
        private final ByteArrayOutputStream out = new ByteArrayOutputStream();
        private final int max;
        private final int limit;
        private final IOException failure;
        private int writes;
        int failures;

        SlowChannel(int max, int limit, IOException failure) {
            this.max = max;
            this.limit = limit;
            this.failure = failure;
        }

        byte[] bytes() {
            return out.toByteArray();
        }

        @Override
        public int write(ByteBuffer source) throws IOException {
            if (out.size() >= limit) {
                failures++;
                throw failure;
            }
            if (++writes % 3 == 0) {
                return 0;
            }
            var bytes = new byte[Math.min(max, source.remaining())];
            source.get(bytes);
            out.writeBytes(bytes);
            return bytes.length;
        }

        @Override
        public boolean isOpen() {
            return true;
        }

        @Override
        public void close() {}
    }

    private static final class GatheringSlowChannel extends SlowChannel implements GatheringByteChannel {
        GatheringSlowChannel(int max, int limit, IOException failure) {
            super(max, limit, failure);
        }

        @Override
        public long write(ByteBuffer[] sources, int offset, int length) throws IOException {
            for (var i = offset; i < offset + length; i++) {
                if (sources[i].hasRemaining()) {
                    return write(sources[i]);
                }
            }
            return 0;
        }

        @Override
        public long write(ByteBuffer[] sources) throws IOException {
            return write(sources, 0, sources.length);
        }
    }
}
