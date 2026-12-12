package com.github.kjetilv.uplift.hash.test;

import static com.github.kjetilv.uplift.hash.HashBackend.JDK;
import static com.github.kjetilv.uplift.hash.HashBackend.OPENSSL;
import static com.github.kjetilv.uplift.hash.HashBackend.OPENSSL_OR_JDK;
import static com.github.kjetilv.uplift.hash.HashKind.K256;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.github.kjetilv.uplift.hash.HashBackend;
import com.github.kjetilv.uplift.hash.HashBuilder;
import com.github.kjetilv.uplift.util.Bytes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/// Runs in its own surefire execution, where `uplift.hash.openssl.library` names a library that does not exist.
/// Skipped in other runs: the library is loaded one time per JVM.
class HashBackendFallbackTest {

    @BeforeEach
    void requireMissingLibrary() {
        assumeTrue(MISSING.equals(System.getProperty("uplift.hash.openssl.library")));
    }

    @Test
    void fallsBackToJdk() {
        assertFalse(HashBackend.openSslAvailable());
        assertTrue(HashBackend.openSslFailure().orElseThrow().contains(MISSING));
        assertEquals(JDK, OPENSSL_OR_JDK.effective());
    }

    @Test
    void strictFails() {
        assertThrows(IllegalStateException.class, OPENSSL::effective);
        assertThrows(IllegalStateException.class, () -> HashBuilder.forKind(K256, OPENSSL));
    }

    @Test
    void fallbackHashesAsJdk() {
        var bytes = Bytes.from("foo".getBytes(UTF_8));
        assertEquals(
                HashBuilder.forKind(K256, JDK).hash(bytes).build(),
                HashBuilder.forKind(K256, OPENSSL_OR_JDK).hash(bytes).build());
    }

    private static final String MISSING = "/nonexistent/libcrypto.dylib";
}
