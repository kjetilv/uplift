package com.github.kjetilv.uplift.s3.test;

import static java.util.Objects.requireNonNull;
import static org.assertj.core.api.Assertions.assertThat;

import module java.base;

import com.github.kjetilv.uplift.kernel.Envs;
import com.github.kjetilv.uplift.s3.DefaultS3Accessor;
import com.github.kjetilv.uplift.s3.S3Accessor;
import com.github.kjetilv.uplift.util.Range;
import java.net.http.HttpClient;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

@Disabled
@SuppressWarnings({"UseOfSystemOutOrSystemErr", "MagicNumber"})
class HumbleS3Test {
    @Test
    void getIds() {
        S3Accessor defaultS3Accessor =
                new DefaultS3Accessor(Envs.actual(), HttpClient.newHttpClient(), "taninim-water", null);

        //        humbleS3Accessor.stream("ids.json").map(BytesIO::readUTF8).ifPresent(IO::println);
        var abc = defaultS3Accessor.remoteInfos("abc");
        assertThat(abc).isNotEmpty().allSatisfy((s, _) -> assertThat(s).startsWith("abc"));

        var contents = UUID.randomUUID().toString();
        defaultS3Accessor.put("foobar.txt", contents);

        var readFoobar = defaultS3Accessor.stream("foobar.txt").map(HumbleS3Test::readUtf8);
        assertThat(readFoobar).hasValue(contents);

        var rangedFoobar =
                defaultS3Accessor.stream("foobar.txt", new Range(2L, 10L, 9L)).map(HumbleS3Test::readUtf8);
        assertThat(rangedFoobar).hasValue(contents.substring(2, 10));

        defaultS3Accessor.remove(List.of("foobar.txt", "ExampleObject.txt"));
    }

    private static String readUtf8(InputStream inputStream) {
        return new String(readBytesFrom(inputStream, inputStream), StandardCharsets.UTF_8);
    }

    private static byte[] readBytesFrom(Object resource, InputStream stream) {
        requireNonNull(stream, "stream");
        try (var baos = new ByteArrayOutputStream()) {
            stream.transferTo(baos);
            return baos.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to read" + (resource == null ? "" : " " + resource), e);
        }
    }
}
