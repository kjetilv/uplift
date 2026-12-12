package com.github.kjetilv.uplift.hash.test;

import static com.github.kjetilv.uplift.hash.HashBackend.JDK;
import static com.github.kjetilv.uplift.hash.HashBackend.OPENSSL;
import static com.github.kjetilv.uplift.hash.HashBackend.OPENSSL_OR_JDK;
import static com.github.kjetilv.uplift.hash.HashKind.K128;
import static com.github.kjetilv.uplift.hash.HashKind.K256;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.kjetilv.uplift.hash.HashBackend;
import com.github.kjetilv.uplift.hash.HashBuilder;
import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.util.Bytes;
import java.io.ByteArrayInputStream;
import java.util.HexFormat;
import java.util.Random;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/// Requires OpenSSL 3 or later, and `--enable-native-access=uplift.hash`
class HashBackendTest {

    @Test
    void openSslIsLoaded() {
        assertTrue(
                HashBackend.openSslAvailable(),
                () -> HashBackend.openSslFailure().orElse("?"));
        assertEquals(OPENSSL, OPENSSL.effective());
        assertEquals(OPENSSL, OPENSSL_OR_JDK.effective());
        assertEquals(JDK, JDK.effective());
    }

    @Test
    void nativeAccessIsGranted() {
        var module = HashBackend.class.getModule();
        assertTrue(module.isNativeAccessEnabled(), module::toString);
    }

    @Test
    void parse() {
        assertEquals(JDK, HashBackend.parse("jdk"));
        assertEquals(OPENSSL, HashBackend.parse("OpenSSL"));
        assertEquals(OPENSSL_OR_JDK, HashBackend.parse("openssl-or-jdk"));
        assertThrows(IllegalArgumentException.class, () -> HashBackend.parse("bouncy"));
    }

    @Test
    void knownMd5() {
        assertEquals("900150983cd24fb0d6963f7d28e17f72", hexOfAbc(K128));
    }

    @Test
    void knownSha3() {
        assertEquals("3a985da74fe225b2045c172d6bd390bd855f086e3e9d525b46bfe24511431532", hexOfAbc(K256));
    }

    @Test
    void sameAsJdk() {
        assertSameAsJdk(K128, HashBackendTest::mixedInput);
        assertSameAsJdk(K256, HashBackendTest::mixedInput);
    }

    @Test
    void sameAsJdkLarge() {
        var large = new byte[3 * 1024 * 1024 + 7];
        new Random(42).nextBytes(large);
        assertSameAsJdk(K128, builder -> builder.hash(Bytes.from(large)));
        assertSameAsJdk(K256, builder -> builder.hash(Bytes.from(large)));
    }

    @Test
    void sameAsJdkForInputStream() {
        assertInputStreamSameAsJdk(K128);
        assertInputStreamSameAsJdk(K256);
    }

    @Test
    void blankWhenEmpty() {
        assertEquals(K128.blank(), HashBuilder.forKind(K128, OPENSSL).build());
        assertEquals(K256.blank(), HashBuilder.forKind(K256, OPENSSL).build());
    }

    @Test
    void reuseAfterBuild() {
        assertReuse(K128);
        assertReuse(K256);
    }

    @Test
    void manyBuildersShareThePool() {
        assertManyBuilders(K128);
        assertManyBuilders(K256);
    }

    @Test
    void parallel() {
        assertParallel(K128);
        assertParallel(K256);
    }

    private static final byte[] RANDOM_BYTES = randomBytes();

    private static byte[] randomBytes() {
        var bytes = new byte[10_000];
        new Random(1).nextBytes(bytes);
        return bytes;
    }

    private static void mixedInput(HashBuilder<Bytes, ?> builder) {
        builder.hash(Bytes.from("foo".getBytes(UTF_8)));
        builder.hash(new Bytes(RANDOM_BYTES, 17, 4000));
        builder.hash(Bytes.from(new byte[0]));
        builder.hash(new Bytes(RANDOM_BYTES, 100, 0));
        builder.hash(Bytes.from("bar".getBytes(UTF_8)));
    }

    private static <H extends HashKind<H>> String hexOfAbc(H kind) {
        var hash = HashBuilder.forKind(kind, OPENSSL)
                .hash(Bytes.from("abc".getBytes(UTF_8)))
                .build();
        return HexFormat.of().formatHex(hash.bytes());
    }

    private static <H extends HashKind<H>> void assertSameAsJdk(H kind, Consumer<HashBuilder<Bytes, H>> input) {
        var jdk = HashBuilder.forKind(kind, JDK);
        var openSsl = HashBuilder.forKind(kind, OPENSSL);
        input.accept(jdk);
        input.accept(openSsl);
        assertEquals(jdk.build(), openSsl.build());
    }

    private static <H extends HashKind<H>> void assertInputStreamSameAsJdk(H kind) {
        assertEquals(
                HashBuilder.forInputStream(kind, JDK)
                        .hash(new ByteArrayInputStream(RANDOM_BYTES))
                        .build(),
                HashBuilder.forInputStream(kind, OPENSSL)
                        .hash(new ByteArrayInputStream(RANDOM_BYTES))
                        .build());
    }

    private static <H extends HashKind<H>> void assertReuse(H kind) {
        var builder = HashBuilder.forKind(kind, OPENSSL);
        var first = builder.hash(Bytes.from("foo".getBytes(UTF_8))).build();
        builder.hash(Bytes.from("zot".getBytes(UTF_8))).build();
        var third = builder.hash(Bytes.from("foo".getBytes(UTF_8))).build();
        assertEquals(first, third);
        assertEquals(
                HashBuilder.forKind(kind, JDK)
                        .hash(Bytes.from("foo".getBytes(UTF_8)))
                        .build(),
                first);
    }

    private static <H extends HashKind<H>> void assertManyBuilders(H kind) {
        var expected =
                HashBuilder.forKind(kind, JDK).hash(Bytes.from(RANDOM_BYTES)).build();
        var builders = IntStream.range(0, 100)
                .mapToObj(_ -> HashBuilder.forKind(kind, OPENSSL))
                .toList();
        builders.forEach(builder -> builder.hash(Bytes.from(RANDOM_BYTES)));
        builders.forEach(builder -> assertEquals(expected, builder.build()));
    }

    private static <H extends HashKind<H>> void assertParallel(H kind) {
        var expected =
                HashBuilder.forKind(kind, JDK).hash(Bytes.from(RANDOM_BYTES)).build();
        IntStream.range(0, 10_000)
                .parallel()
                .forEach(_ -> assertEquals(
                        expected,
                        HashBuilder.forKind(kind, OPENSSL)
                                .hash(Bytes.from(RANDOM_BYTES))
                                .build()));
    }
}
