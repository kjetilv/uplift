package com.github.kjetilv.uplift.hash;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_LONG;

import module java.base;

/// Binds the digest functions of OpenSSL `libcrypto` (3.0 or later) with the foreign function API. The library is
/// loaded one time, on first use. If it cannot be loaded, the reason is kept, see [#failure()].
///
/// Library candidates come from the system property `uplift.hash.openssl.library` (comma-separated), or from a list
/// of known locations for the platform. On macOS, only absolute paths are used: macOS stops a process that loads
/// the system `libcrypto` by its bare name.
///
/// After binding, the library is checked: it must give the same digests as the JDK for a fixed input.
///
/// The functions are called through the [Downcalls] handles, which take the function address as the first argument.
/// A native image must initialize [Downcalls] at build time. Then the handles are constants, and each call is a direct
/// call. With run-time initialization, each call is about 90 times slower. The `native-image.properties` of this
/// module sets the build-time initialization.
///
/// @param location Library that was loaded
/// @param md5      `EVP_MD` for MD5
/// @param sha3256  `EVP_MD` for SHA3-256
/// @param ctxNew   Address of `EVP_MD_CTX *EVP_MD_CTX_new(void)`
/// @param ctxFree  Address of `void EVP_MD_CTX_free(EVP_MD_CTX *ctx)`
/// @param init     Address of `int EVP_DigestInit_ex2(EVP_MD_CTX *ctx, const EVP_MD *type, const OSSL_PARAM params[])`
/// @param update   Address of `int EVP_DigestUpdate(EVP_MD_CTX *ctx, const void *d, size_t cnt)`, critical, heap
///                 access
/// @param fin      Address of `int EVP_DigestFinal_ex(EVP_MD_CTX *ctx, unsigned char *md, unsigned int *s)`, critical,
///                 heap access
record OpenSslLibrary(
        String location,
        MemorySegment md5,
        MemorySegment sha3256,
        MemorySegment ctxNew,
        MemorySegment ctxFree,
        MemorySegment init,
        MemorySegment update,
        MemorySegment fin) {

    static Optional<OpenSslLibrary> instance() {
        return Holder.OUTCOME.library();
    }

    static Optional<String> failure() {
        return Holder.OUTCOME.failure();
    }

    static OpenSslLibrary require() {
        return instance()
                .orElseThrow(() -> new IllegalStateException(
                        "OpenSSL is not available: " + failure().orElse("unknown reason")));
    }

    MemorySegment md(HashKind<?> kind) {
        return switch (kind) {
            case HashKind.K128 _ -> md5;
            case HashKind.K256 _ -> sha3256;
        };
    }

    /// @return A new `EVP_MD_CTX`, freed when the returned segment becomes unreachable
    MemorySegment newContext() {
        MemorySegment context;
        try {
            context = (MemorySegment) Downcalls.CTX_NEW.invokeExact(ctxNew);
        } catch (Throwable e) {
            throw new IllegalStateException("EVP_MD_CTX_new failed", e);
        }
        if (context.equals(MemorySegment.NULL)) {
            throw new IllegalStateException("EVP_MD_CTX_new returned NULL");
        }
        return context.reinterpret(Arena.ofAuto(), this::free);
    }

    void init(MemorySegment context, MemorySegment md) {
        int result;
        try {
            result = (int) Downcalls.INIT.invokeExact(init, context, md, MemorySegment.NULL);
        } catch (Throwable e) {
            throw new IllegalStateException("EVP_DigestInit_ex2 failed", e);
        }
        check(result, "EVP_DigestInit_ex2");
    }

    void update(MemorySegment context, MemorySegment data) {
        int result;
        try {
            result = (int) Downcalls.UPDATE.invokeExact(update, context, data, data.byteSize());
        } catch (Throwable e) {
            throw new IllegalStateException("EVP_DigestUpdate failed", e);
        }
        check(result, "EVP_DigestUpdate");
    }

    void finish(MemorySegment context, byte[] target) {
        int result;
        try {
            result = (int) Downcalls.FIN.invokeExact(fin, context, MemorySegment.ofArray(target), MemorySegment.NULL);
        } catch (Throwable e) {
            throw new IllegalStateException("EVP_DigestFinal_ex failed", e);
        }
        check(result, "EVP_DigestFinal_ex");
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + location + "]";
    }

    private void free(MemorySegment context) {
        try {
            Downcalls.CTX_FREE.invokeExact(ctxFree, context);
        } catch (Throwable e) {
            throw new IllegalStateException("EVP_MD_CTX_free failed", e);
        }
    }

    private static final String PROPERTY = "uplift.hash.openssl.library";

    private static final List<String> MAC_CANDIDATES = List.of(
            "/opt/homebrew/lib/libcrypto.dylib",
            "/opt/homebrew/opt/openssl@3/lib/libcrypto.3.dylib",
            "/usr/local/lib/libcrypto.dylib",
            "/usr/local/opt/openssl@3/lib/libcrypto.3.dylib",
            "/opt/local/lib/libcrypto.dylib");

    private static final List<String> LINUX_CANDIDATES = List.of("libcrypto.so.3", "libcrypto.so.4", "libcrypto.so");

    private static final byte[] PROBE = "uplift-hash OpenSSL probe".getBytes(StandardCharsets.US_ASCII);

    private static boolean macOs() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");
    }

    private static List<String> candidates() {
        return Optional.ofNullable(System.getProperty(PROPERTY))
                .filter(value -> !value.isBlank())
                .map(value -> Arrays.stream(value.split(","))
                        .map(String::trim)
                        .filter(candidate -> !candidate.isEmpty())
                        .toList())
                .orElseGet(() -> macOs()
                        ? MAC_CANDIDATES
                        : System.getProperty("os.name", "")
                                        .toLowerCase(Locale.ROOT)
                                        .contains("linux")
                                ? LINUX_CANDIDATES
                                : List.of());
    }

    /// Tries each candidate in order. Native access, linkage and native-image registration problems all show up
    /// here, as different [Throwable] types, so all of them are caught.
    private static Outcome load() {
        var candidates = candidates();
        if (candidates.isEmpty()) {
            return Outcome.failed("No library candidates for " + System.getProperty("os.name") + ", set " + PROPERTY);
        }
        var failures = new ArrayList<String>();
        for (var candidate : candidates) {
            try {
                return Outcome.loaded(verified(bind(candidate)));
            } catch (Throwable e) {
                failures.add(candidate + ": " + e);
            }
        }
        return Outcome.failed(String.join("; ", failures));
    }

    private static SymbolLookup lookup(String candidate) {
        if (candidate.contains("/")) {
            var path = Path.of(candidate);
            if (!Files.isRegularFile(path)) {
                throw new IllegalArgumentException("Not found");
            }
            return SymbolLookup.libraryLookup(path, Arena.global());
        }
        if (macOs()) {
            throw new IllegalArgumentException("A bare library name is not used on macOS, set an absolute path");
        }
        return SymbolLookup.libraryLookup(candidate, Arena.global());
    }

    private static OpenSslLibrary bind(String candidate) throws Throwable {
        if (ADDRESS.byteSize() != JAVA_LONG.byteSize()) {
            throw new IllegalStateException("Only 64-bit platforms are supported");
        }
        var lookup = lookup(candidate);
        var linker = Linker.nativeLinker();
        var fetch = linker.downcallHandle(
                lookup.findOrThrow("EVP_MD_fetch"), FunctionDescriptor.of(ADDRESS, ADDRESS, ADDRESS, ADDRESS));
        var size =
                linker.downcallHandle(lookup.findOrThrow("EVP_MD_get_size"), FunctionDescriptor.of(JAVA_INT, ADDRESS));
        return new OpenSslLibrary(
                candidate,
                fetch(fetch, size, HashKind.K128),
                fetch(fetch, size, HashKind.K256),
                lookup.findOrThrow("EVP_MD_CTX_new"),
                lookup.findOrThrow("EVP_MD_CTX_free"),
                lookup.findOrThrow("EVP_DigestInit_ex2"),
                lookup.findOrThrow("EVP_DigestUpdate"),
                lookup.findOrThrow("EVP_DigestFinal_ex"));
    }

    /// Fetches an `EVP_MD` from the default library context. It is never freed: it lives as long as the process.
    private static MemorySegment fetch(MethodHandle fetch, MethodHandle size, HashKind<?> kind) throws Throwable {
        try (var arena = Arena.ofConfined()) {
            var md = (MemorySegment)
                    fetch.invokeExact(MemorySegment.NULL, arena.allocateFrom(kind.algorithm()), MemorySegment.NULL);
            if (md.equals(MemorySegment.NULL)) {
                throw new IllegalStateException("EVP_MD_fetch found no " + kind.algorithm());
            }
            var bytes = (int) size.invokeExact(md);
            if (bytes != kind.byteCount()) {
                throw new IllegalStateException(
                        kind.algorithm() + " gives " + bytes + " bytes, expected " + kind.byteCount());
            }
            return md;
        }
    }

    private static OpenSslLibrary verified(OpenSslLibrary library) throws Exception {
        for (HashKind<?> kind : List.of(HashKind.K128, HashKind.K256)) {
            var engine = OpenSslEngine.create(library, kind);
            engine.update(PROBE, 0, PROBE.length);
            var actual = engine.finish();
            var expected = MessageDigest.getInstance(kind.algorithm()).digest(PROBE);
            if (!Arrays.equals(actual, expected)) {
                throw new IllegalStateException(kind.algorithm() + " digest differs from the JDK digest");
            }
        }
        return library;
    }

    private static void check(int result, String function) {
        if (result != 1) {
            throw new IllegalStateException(function + " returned " + result);
        }
    }

    private record Outcome(Optional<OpenSslLibrary> library, Optional<String> failure) {

        static Outcome loaded(OpenSslLibrary library) {
            return new Outcome(Optional.of(library), Optional.empty());
        }

        static Outcome failed(String failure) {
            return new Outcome(Optional.empty(), Optional.of(failure));
        }
    }

    /// Downcall handles without a target address. The address is the first argument. They do not depend on the
    /// library, so a native image can create them at build time and treat them as constants.
    private static final class Downcalls {

        private static final Linker LINKER = Linker.nativeLinker();

        private static final MethodHandle CTX_NEW = LINKER.downcallHandle(FunctionDescriptor.of(ADDRESS));

        private static final MethodHandle CTX_FREE = LINKER.downcallHandle(FunctionDescriptor.ofVoid(ADDRESS));

        private static final MethodHandle INIT =
                LINKER.downcallHandle(FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, ADDRESS));

        private static final MethodHandle UPDATE = LINKER.downcallHandle(
                FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, JAVA_LONG), Linker.Option.critical(true));

        private static final MethodHandle FIN = LINKER.downcallHandle(
                FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, ADDRESS), Linker.Option.critical(true));
    }

    private static final class Holder {

        private static final Outcome OUTCOME = load();
    }
}
