package com.github.kjetilv.uplift.fq.test.paths;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import module java.base;

import com.github.kjetilv.uplift.fq.paths.ffm.ChannelWriter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

class ChannelWriterTest {
    @TempDir
    private Path tempDir;

    /// The remaining bytes are written, for buffers where they are fewer than the capacity
    @Test
    @Timeout(value = 10, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void writesRemainingBytes() throws IOException {
        var file = tempDir.resolve("lines.txt");
        var writer = new ChannelWriter<ByteBuffer>(
                new RandomAccessFile(file.toFile(), "rw"),
                Function.identity(),
                () -> ByteBuffer.wrap("\n".getBytes(UTF_8)));
        writer.write(
                ByteBuffer.allocate(100).put("partly filled".getBytes(UTF_8)).flip());
        writer.write(ByteBuffer.wrap("skip this".getBytes(UTF_8)).position(5));
        writer.write(ByteBuffer.wrap("full".getBytes(UTF_8)));
        writer.write(ByteBuffer.allocate(0));
        writer.close();
        assertThat(file).hasContent("partly filled\nthis\nfull\n\n");
    }
}
