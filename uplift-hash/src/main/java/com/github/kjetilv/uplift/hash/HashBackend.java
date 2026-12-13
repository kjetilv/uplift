package com.github.kjetilv.uplift.hash;

import module java.base;

/// Selects the implementation that computes digests.
///
/// The default backend comes from the system property `uplift.hash.backend`, read one time:
///
/// * `jdk` (default): [#JDK]
/// * `openssl`: [#OPENSSL]
/// * `openssl-or-jdk`: [#OPENSSL_OR_JDK]
///
/// The OpenSSL backends call `libcrypto` through the foreign function API. The JVM must grant native access to
/// this module, with `--enable-native-access=uplift.hash`. The system property `uplift.hash.openssl.library` sets
/// the library to load: an absolute path, or a comma-separated list of paths. Without it, a list of known locations
/// for the platform is tried.
///
/// All backends give the same hash for the same bytes.
public enum HashBackend {

    /// [MessageDigest] from the JDK security providers
    JDK,

    /// OpenSSL `libcrypto`. Fails if the library cannot be loaded.
    OPENSSL,

    /// OpenSSL `libcrypto` if the library can be loaded, else [#JDK]
    OPENSSL_OR_JDK;

    /// @return The backend set by the system property `uplift.hash.backend`, or [#JDK] if not set
    /// @throws IllegalArgumentException If the property value is not recognized
    public static HashBackend configured() {
        return Configured.BACKEND;
    }

    /// @return True iff OpenSSL was loaded
    public static boolean openSslAvailable() {
        return OpenSslLibrary.instance().isPresent();
    }

    /// @return The reason OpenSSL could not be loaded, or empty if it was loaded
    public static Optional<String> openSslFailure() {
        return OpenSslLibrary.failure();
    }

    /// Parse a backend name: `jdk`, `openssl` or `openssl-or-jdk`. Case and `-`/`_` are not significant.
    ///
    /// @param name Name
    /// @return Backend
    /// @throws IllegalArgumentException If the name is not recognized
    public static HashBackend parse(String name) {
        var normalized = Objects.requireNonNull(name, "name")
                .trim()
                .toUpperCase(Locale.ROOT)
                .replace('-', '_');
        return Arrays.stream(values())
                .filter(backend -> backend.name().equals(normalized))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown hash backend: " + name + ", expected one of jdk, openssl, openssl-or-jdk"));
    }

    /// @return The backend that computes the digests: [#JDK] or [#OPENSSL]
    /// @throws IllegalStateException If this is [#OPENSSL] and the library cannot be loaded
    public HashBackend effective() {
        return switch (this) {
            case JDK -> JDK;
            case OPENSSL -> {
                OpenSslLibrary.require();
                yield OPENSSL;
            }
            case OPENSSL_OR_JDK -> openSslAvailable() ? OPENSSL : JDK;
        };
    }

    <H extends HashKind<H>> ByteDigest<H> byteDigest(H kind) {
        var pool = switch (effective()) {
            case OPENSSL -> OpenSslEngine.pool(kind);
            case JDK, OPENSSL_OR_JDK -> JdkEngine.pool(kind);
        };
        return new PooledByteDigest<>(kind, pool);
    }

    private static final String PROPERTY = "uplift.hash.backend";

    private static final class Configured {

        private static final HashBackend BACKEND = Optional.ofNullable(System.getProperty(PROPERTY))
                .filter(value -> !value.isBlank())
                .map(HashBackend::parse)
                .orElse(JDK);
    }
}
