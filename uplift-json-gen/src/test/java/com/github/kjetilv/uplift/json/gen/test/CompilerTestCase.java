package com.github.kjetilv.uplift.json.gen.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import module java.base;

import com.github.kjetilv.uplift.json.Json.Io;
import com.github.kjetilv.uplift.json.anno.CsvRecord;
import com.github.kjetilv.uplift.json.anno.JsonRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@SuppressWarnings("SameParameterValue")
@Execution(ExecutionMode.CONCURRENT)
public class CompilerTestCase {
    private static final Logger log = LoggerFactory.getLogger(CompilerTestCase.class);

    @SuppressWarnings({"unused", "FieldCanBeLocal"})
    @RegisterExtension
    private AfterEachCallback afterTestExecutionCallback = this::afterExecutionCallback;

    private Session session;
    private TestInfo testInfo;

    @TempDir
    private Path tempDirectory;

    @BeforeEach
    void update(TestInfo testInfo) {
        this.testInfo = testInfo;
    }

    /// Verify roundtrip JSON/record type, with the record annotated with [JsonRecord].
    ///
    /// @param java Java code
    /// @param jsons JSON expressions that should survive parsing, writing, and parsing back
    protected void verifyJsonRoundTrip(String java, String... jsons) {
        verifyRoundTrip(withImports(java), Session::readAndVerify, jsons);
    }

    /// Verify roundtrip CSV/record type, with the record annotated with [CsvRecord].
    ///
    /// @param java Java code
    /// @param csvs CSV documents, each with a header row and one data row, that should survive parsing, writing,
    ///             and parsing back
    protected void verifyCsvRoundTrip(String java, String... csvs) {
        verifyRoundTrip(withImports(java, CsvRecord.class), Session::readAndVerifyCsv, csvs);
    }

    /// Verify what is written after reading into the record: the written JSON has the same values as the
    /// expected JSON, as read by the plain parser.
    ///
    /// @param java     Java code
    /// @param json     JSON to read
    /// @param expected JSON with the values expected to be written
    protected void verifyWritten(String java, String json, String expected) {
        for (var source : List.of(withImports(java), addPackage(withImports(java)))) {
            session = compilerSession(source);
            assertThat(session.compilationFailed())
                    .describedAs("Compilation failed:\n%s", session.compileError())
                    .isFalse();
            var written = session.write(session.read(json));
            assertThat(Io.strings().object(written))
                    .describedAs("Written from %s: %s", json, written)
                    .isEqualTo(Io.strings().object(expected));
        }
    }

    /// Verify that values survive reading into the record and writing back: the written JSON has the same
    /// values as the input, as read by the plain parser.
    ///
    /// @param java  Java code
    /// @param jsons JSON expressions
    protected void verifyValuesKept(String java, String... jsons) {
        for (var source : List.of(withImports(java), addPackage(withImports(java)))) {
            session = compilerSession(source);
            assertThat(session.compilationFailed())
                    .describedAs("Compilation failed:\n%s", session.compileError())
                    .isFalse();
            for (var json : jsons) {
                var written = session.write(session.read(json));
                assertThat(Io.strings().object(written))
                        .describedAs("Written from %s: %s", json, written)
                        .isEqualTo(Io.strings().object(json));
            }
        }
    }

    /// Compiles a record with `@JsonRecord`, and checks that the compilation succeeded.
    ///
    /// @param java Java code
    /// @return Session for reading and writing the record
    protected Session compiled(String java) {
        session = compilerSession(withImports(java));
        assertThat(session.compilationFailed())
                .describedAs("Compilation failed:\n%s", session.compileError())
                .isFalse();
        return session;
    }

    /// Compiles a record with `@JsonRecord`, together with types in other packages, and checks that the compilation
    /// succeeded.
    ///
    /// @param java Java code
    /// @param otherSources Sources of other types, each with a package and one public type
    /// @return Session for reading and writing the record
    protected Session compiledWith(String java, String... otherSources) {
        return compiledWithOptions(List.of(), java, otherSources);
    }

    /// Compiles a record with `@JsonRecord`, together with types in other packages, and checks that the compilation
    /// succeeded.
    ///
    /// @param options Compiler options, such as `-Akey=value` for the processor
    /// @param java Java code
    /// @param otherSources Sources of other types, each with a package and one public type
    /// @return Session for reading and writing the record
    protected Session compiledWithOptions(List<String> options, String java, String... otherSources) {
        var packageDeclaration = PACKAGE_DECLARATION.matcher(java);
        var source = packageDeclaration.lookingAt()
                ? packageDeclaration.group() + withImports(java.substring(packageDeclaration.end()))
                : withImports(java);
        session =
                Sessions.session(source.replace("TESTNAME", testName()), List.of(otherSources), options, tempDirectory);
        assertThat(session.compilationFailed())
                .describedAs("Compilation failed:\n%s", session.compileError())
                .isFalse();
        return session;
    }

    /// @param className Simple name of a class generated in the last compilation
    /// @return Source of the class, with the decoration removed
    protected String generatedSource(String className) {
        return undecorated(decoratedSource(className));
    }

    /// @param className Simple name of a class generated in the last compilation
    /// @return Source of the class, as written
    protected String decoratedSource(String className) {
        return session.generatedFiles().stream()
                .filter(path -> path.getFileName().toString().equals(className + ".java"))
                .findFirst()
                .map(path -> {
                    try {
                        return Files.readString(path);
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                })
                .orElseThrow(() -> new AssertionError("No " + className + " in " + session.generatedFiles()));
    }

    /// Verify that reading fails, with a message somewhere in the cause chain.
    ///
    /// @param java    Java code
    /// @param json    JSON expression
    /// @param message Expected part of a message in the cause chain
    protected void verifyReadFails(String java, String json, String message) {
        session = compilerSession(withImports(java));
        assertThat(session.compilationFailed())
                .describedAs("Compilation failed:\n%s", session.compileError())
                .isFalse();
        assertThatThrownBy(() -> session.read(json))
                .describedAs("Read from %s", json)
                .satisfies(e -> assertThat(Stream.iterate(e, Objects::nonNull, Throwable::getCause)
                                .map(Throwable::getMessage)
                                .filter(Objects::nonNull)
                                .anyMatch(text -> text.contains(message)))
                        .describedAs("Cause chain of %s mentions %s", e, message)
                        .isTrue());
    }

    /// Verify that two JSON expressions are read to equal objects.
    ///
    /// @param java Java code
    /// @param json JSON expression
    /// @param expectedJson JSON expression that should read to the same object
    protected void verifyReadsAs(String java, String json, String expectedJson) {
        for (var source : List.of(withImports(java), addPackage(withImports(java)))) {
            session = compilerSession(source);
            assertThat(session.compilationFailed())
                    .describedAs("Compilation failed:\n%s", session.compileError())
                    .isFalse();
            assertThat(session.read(json)).describedAs("Read from %s", json).isEqualTo(session.read(expectedJson));
        }
    }

    /// Verify that annotation processing rejects the record type.
    ///
    /// @param java Java code
    /// @param expectedMessage Fragment expected in the compilation error
    protected void verifyCompilationFails(String java, String expectedMessage) {
        session = compilerSession(withImports(java));
        assertThat(session.compilationFailed())
                .describedAs("Compilation should fail")
                .isTrue();
        assertThat(Stream.iterate(session.compileError(), Objects::nonNull, Throwable::getCause)
                        .map(Throwable::getMessage)
                        .filter(Objects::nonNull)
                        .anyMatch(message -> message.contains(expectedMessage)))
                .describedAs("Compilation error should mention `%s`: %s", expectedMessage, session.compileError())
                .isTrue();
        session = null;
    }

    /// Verify that annotation processing rejects the record type, annotated with [CsvRecord] only.
    ///
    /// @param java Java code
    /// @param expectedMessage Fragment expected in the compilation error
    protected void verifyCsvCompilationFails(String java, String expectedMessage) {
        verifyCompilationFailsWith(java, expectedMessage, CsvRecord.class);
    }

    /// Verify that annotation processing rejects the record type.
    ///
    /// @param java Java code
    /// @param expectedMessage Fragment expected in the compilation error
    /// @param annotations Annotations on the record. None if the Java code has them
    @SafeVarargs
    protected final void verifyCompilationFailsWith(
            String java, String expectedMessage, Class<? extends java.lang.annotation.Annotation>... annotations) {
        session = compilerSession(withImports(java, annotations));
        assertThat(session.compilationFailed())
                .describedAs("Compilation should fail")
                .isTrue();
        assertThat(Stream.iterate(session.compileError(), Objects::nonNull, Throwable::getCause)
                        .map(Throwable::getMessage)
                        .filter(Objects::nonNull)
                        .anyMatch(message -> message.contains(expectedMessage)))
                .describedAs("Compilation error should mention `%s`: %s", expectedMessage, session.compileError())
                .isTrue();
        session = null;
    }

    /// Compile the record type with the given annotations, and return the generated reader and writer class.
    ///
    /// @param java Java code, with a record named by `className`
    /// @param rwClass Simple name of the generated reader and writer class
    /// @param annotations Annotations on the record
    /// @return Source of the generated class
    @SafeVarargs
    protected final String generatedRW(
            String java, String rwClass, Class<? extends java.lang.annotation.Annotation>... annotations) {
        session = compilerSession(withImports(java, annotations));
        assertThat(session.compilationFailed())
                .describedAs("Compilation failed:\n%s", session.compileError())
                .isFalse();
        return generatedSource(rwClass);
    }

    /// Verify roundtrip between CSV and JSON, with the record annotated with [JsonRecord] and [CsvRecord]. Each CSV
    /// document is read, written as JSON and read back, then written as CSV and read back.
    ///
    /// @param java Java code
    /// @param csvs CSV documents, each with a header row and one data row
    protected void verifyCsvJsonRoundTrip(String java, String... csvs) {
        verifyRoundTrip(withImports(java, JsonRecord.class, CsvRecord.class), Session::readAndVerifyCsvJson, csvs);
    }

    private Session compilerSession(String java) {
        var source = java.replace("TESTNAME", testName());
        return Sessions.session(source, tempDirectory);
    }

    private String testName() {
        return PARS.matcher(testInfo.getDisplayName()).replaceAll("").toLowerCase(Locale.ROOT);
    }

    private void afterExecutionCallback(ExtensionContext context) {
        var generatedFiles = Stream.ofNullable(session)
                .map(Session::generatedFiles)
                .flatMap(List::stream)
                .sorted(Comparator.comparing(path -> {
                    try {
                        return Files.getLastModifiedTime(path);
                    } catch (Exception e) {
                        return FileTime.from(Instant.EPOCH);
                    }
                }))
                .toList();
        link();
        Optional.ofNullable(session)
                .map(Session::compileError)
                .or(context::getExecutionException)
                .ifPresentOrElse(
                        compileError -> {
                            log.error("Compilation failed", compileError);
                            if (session == null) {
                                log.warn("Session not created, aborting print phase");
                                return;
                            }
                            log.info(
                                    "Generated files failed: {}",
                                    session.generatedFilesDir().toUri());
                            Stream.iterate(compileError, Objects::nonNull, Throwable::getCause)
                                    .forEach(cause -> {
                                        var top = Arrays.stream(cause.getStackTrace())
                                                .takeWhile(beforeCutoff(context))
                                                .toArray(StackTraceElement[]::new);
                                        cause.setStackTrace(top);
                                    });

                            generatedFiles.stream()
                                    .filter(causes(compileError))
                                    .findFirst()
                                    .ifPresentOrElse(
                                            offendingFile -> {
                                                print(offendingFile);
                                                log.error("That didn't work!", compileError);
                                            },
                                            () -> {
                                                generatedFiles.forEach(this::print);
                                                log.error(
                                                        "That didn't work! Not sure where the error occurred, {} files"
                                                                + " generated",
                                                        generatedFiles.size(),
                                                        compileError);
                                            });
                            log.info(
                                    "Generated files failed: {}",
                                    session.generatedFilesDir().toUri());
                        },
                        () -> {
                            generatedFiles.forEach(this::print);
                            if (PRINT_GENERATED) {
                                log.info("That worked out nicely");
                            }
                        });
        session = null;
        afterTestExecutionCallback = null;
    }

    private void link() {
        if (session == null) {
            log.warn("Session not created, aborting link phase");
            return;
        }
        try {
            var tempFiles = session.generatedDir();
            var localCopy = Path.of("build/generated/sources/annotationProcessor/java/main/");
            var localCopyPackage = session.packageDir()
                    .map(localCopy::resolve)
                    .map(CompilerTestCase::createDirs)
                    .orElse(localCopy);
            var tempfilesPackage = session.packageDir().map(tempFiles::resolve).orElse(tempFiles);
            try (var files = Files.walk(localCopyPackage).filter(Files::isRegularFile)) {
                files.forEach(CompilerTestCase::rm);
            }
            try (var dirs =
                    Files.walk(localCopyPackage).filter(Files::isDirectory).sorted(LONGEST_FIRST)) {
                dirs.forEach(CompilerTestCase::rm);
            }
            try (var dirs = Files.walk(tempfilesPackage).filter(Files::isDirectory)) {
                createDirs(tempfilesPackage, localCopyPackage, dirs);
            }
            try (var files = Files.walk(tempfilesPackage).filter(Files::isRegularFile)) {
                copyFiles(tempfilesPackage, localCopyPackage, files);
            }
            try (var dirs = Files.walk(localCopy)) {
                dirs.filter(Files::isDirectory)
                        .filter(CompilerTestCase::isEmpty)
                        .forEach(CompilerTestCase::rm);
            }
        } catch (Exception e) {
            if (session.compileError() == null) {
                throw new IllegalStateException(e);
            }
            if (e instanceof NoSuchFileException) {
                log.warn("Failed to copy files after compile error: {}", e.toString());
                return;
            }
            var illegalStateException = new IllegalStateException("Failed to link: ", e);
            illegalStateException.addSuppressed(session.compileError());
            throw illegalStateException;
        }
    }

    private void print(Path file) {
        if (PRINT_GENERATED) {
            log.info("{}", session.generatedFile(file));
            try (var lines = Files.lines(file)) {
                lines.forEach(line -> IO.println("⏐⏐    " + line));
            } catch (Exception e) {
                throw new IllegalStateException("Failed to read " + file, e);
            }
        }
    }

    private void verifyRoundTrip(String java, BiConsumer<Session, String> verifier, String... texts) {
        for (var source : List.of(java, addPackage(java))) {
            session = compilerSession(source);
            assertThat(session.compilationFailed())
                    .describedAs(
                            "%sackaged version: Compilation failed:\n%s",
                            source.startsWith("package") ? "P" : "Unp", session.compileError())
                    .isFalse();
            for (var text : texts) {
                verifier.accept(session, text);
            }
        }
    }

    private static final Pattern PACKAGE_DECLARATION = Pattern.compile("\\s*package\\s+[^;]+;\\s*");
    private static final Pattern PARS = Pattern.compile("\\(\\)");
    private static final Comparator<Path> LONGEST_FIRST =
            Comparator.comparing(Path::getNameCount).reversed();
    private static final boolean PRINT_GENERATED = Boolean.getBoolean("print-generated");
    /// Import statements at the start of the Java code. They must come before the annotations
    private static final Pattern IMPORTS = Pattern.compile("(\\s*import\\s+[^;]+;)+\\s*");

    /// Canvas comments of a decorated source, see `Decoration`. Group 1 is a canvas comment before the code
    private static final Pattern CANVAS = Pattern.compile("^(/\\* [^*/]* \\*/ )?(.*?)( /\\* [^*/]* \\*/)?$");

    /// A canvas line with no code
    private static final Pattern CANVAS_LINE = Pattern.compile("^/\\* [^*/]* \\*/$");

    /// @param source Source, decorated or not
    /// @return Source without canvas comments. Indentation is kept
    protected static String undecorated(String source) {
        return source.lines()
                        .map(line -> {
                            if (CANVAS_LINE.matcher(line).matches()) {
                                return "";
                            }
                            var matcher = CANVAS.matcher(line);
                            if (!matcher.matches()) {
                                return line;
                            }
                            var indentation = Optional.ofNullable(matcher.group(1))
                                    .map(left -> " ".repeat(left.length()))
                                    .orElse("");
                            return (indentation + matcher.group(2)).stripTrailing();
                        })
                        .collect(Collectors.joining("\n"))
                + (source.endsWith("\n") ? "\n" : "");
    }

    private static String withImports(String java) {
        return withImports(java, JsonRecord.class);
    }

    @SafeVarargs
    private static String withImports(String java, Class<? extends java.lang.annotation.Annotation>... annotations) {
        var annotationLines = Arrays.stream(annotations)
                .map(annotation -> "@" + annotation.getName() + "\n")
                .collect(Collectors.joining());
        var imports = IMPORTS.matcher(java);
        var importLines = imports.lookingAt() ? imports.group().strip() + "\n" : "";
        var declaration = imports.lookingAt() ? java.substring(imports.end()) : java;
        // language=java
        return """
            import module java.base;
            import module java.net.http;
            """ + importLines + "\n" + annotationLines + declaration;
    }

    @SuppressWarnings("EmptyClass")
    private static String addPackage(String java) {
        // language=java
        return """
            package junker.barabas.TESTNAME;

            """ + java;
    }

    private static boolean isEmpty(Path dir) {
        try (var list = Files.list(dir)) {
            return list.findAny().isEmpty();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to list " + dir, e);
        }
    }

    private static void rm(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (Exception e) {
            throw new RuntimeException("Failed to delete " + path, e);
        }
    }

    private static void createDirs(Path source, Path target, Stream<Path> paths) {
        paths.map(source::relativize).map(target::resolve).forEach(CompilerTestCase::createDirs);
    }

    private static Path createDirs(Path path) {
        try {
            return Files.createDirectories(path);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create " + path, e);
        }
    }

    private static void copyFiles(Path source, Path target, Stream<Path> paths) {
        paths.forEach(path -> {
            try {
                var copy = target.resolve(source.relativize(path));
                Files.copy(path, copy);
            } catch (Exception e) {
                throw new RuntimeException("Failed to create " + path, e);
            }
        });
    }

    private static Predicate<StackTraceElement> beforeCutoff(ExtensionContext context) {
        return context.getTestMethod()
                .map(method -> method.getDeclaringClass().getName() + "." + method.getName())
                .map(cutoff -> {
                    var cutoffSeen = new AtomicBoolean();
                    return (Predicate<StackTraceElement>) stackTraceElement -> {
                        if (cutoffSeen.get()) {
                            return false;
                        }
                        cutoffSeen.set(stackTraceElement.toString().contains(cutoff));
                        return true;
                    };
                })
                .orElse(_ -> true);
    }

    private static Predicate<Path> causes(Throwable compileError) {
        var message = compileError.toString();
        return path -> message.contains(path.getFileName().toString());
    }
}
