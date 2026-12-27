package com.github.kjetilv.uplift.json.gen.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;
import static java.util.Locale.ROOT;
import static javax.tools.StandardLocation.CLASS_OUTPUT;
import static javax.tools.StandardLocation.CLASS_PATH;
import static javax.tools.StandardLocation.SOURCE_OUTPUT;
import static org.slf4j.LoggerFactory.getLogger;

import module java.base;

import com.github.kjetilv.uplift.json.gen.JsonRecordProcessor;
import com.github.kjetilv.uplift.json.rw.CsvRW;
import com.github.kjetilv.uplift.json.rw.JsonRW;
import com.github.kjetilv.uplift.json.rw.RecordReader;
import com.github.kjetilv.uplift.json.rw.RecordWriter;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import javax.tools.ToolProvider;
import org.slf4j.Logger;

final class SessionsImpl {
    private static final Logger log = getLogger("javac");

    static Session session(String source, List<String> otherSources, List<String> options, Path tempDirectory) {
        var compiler = ToolProvider.getSystemJavaCompiler();
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        var fileManager = compiler.getStandardFileManager(diagnostics, ROOT, UTF_8);

        var tmp = tempDirectory == null ? tmp() : tempDirectory;
        var srcDir = createTemp(tmp, "src");
        var classOut = createTemp(tmp, "classes");
        var srcOut = createTemp(tmp, "gen-src");

        var src = source.trim() + "\n";
        var fqName = derive(src);
        var file = fqName.replace('.', '/') + ".java";
        var sourceFile = writeSource(srcDir, file, src);
        var otherSourceFiles = otherSources.stream()
                .map(String::trim)
                .map(other -> writeSource(srcDir, typeFile(other), other))
                .toList();

        try {
            fileManager.setLocationFromPaths(CLASS_PATH, compileClasspath());
            fileManager.setLocationFromPaths(CLASS_OUTPUT, List.of(classOut));
            fileManager.setLocationFromPaths(SOURCE_OUTPUT, List.of(srcOut));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to set file manager locations on " + fileManager, e);
        }

        var url = url(classOut);
        var urlClassLoader = URLClassLoader.newInstance(
                new URL[] {url}, Thread.currentThread().getContextClassLoader());

        try (var compilerOut = new ByteArrayOutputStream();
                var out = new PrintWriter(new OutputStreamWriter(compilerOut, UTF_8))) {
            var units = fileManager.getJavaFileObjectsFromPaths(
                    Stream.concat(Stream.of(sourceFile), otherSourceFiles.stream())
                            .toList());
            var task = compiler.getTask(
                    out,
                    fileManager,
                    diagnostic -> {
                        if (Objects.requireNonNull(diagnostic.getKind()) == Diagnostic.Kind.ERROR) {
                            throw new IllegalStateException("Compilation failure: " + diagnostic);
                        }
                        var diagnosticString = diagnostic.toString();
                        if (diagnosticString.contains("warning: Supported source version")) {
                            return;
                        }
                        log.warn(diagnosticString);
                    },
                    options.isEmpty() ? null : options,
                    null,
                    units);
            task.setProcessors(List.of(new JsonRecordProcessor()));
            var ok = task.call();
            if (ok == null || !ok) {
                throw new IllegalStateException("Compilation failed for source file: " + sourceFile);
            }
            compilerOut.close();
            if (!compilerOut.toString(UTF_8).isEmpty()) {
                log.warn("Compilation produced output: {}", compilerOut.toString(UTF_8));
            }
            copySources(srcDir, srcOut);
            return new SessionImpl(fqName, src, srcOut, classOut, urlClassLoader, null);
        } catch (Exception e) {
            return new SessionImpl(fqName, src, srcOut, classOut, urlClassLoader, e);
        }
    }

    private SessionsImpl() {}

    private static final Pattern PACKAGE = Pattern.compile("^package ([\\p{Alnum}.]+)\\s*;\\s*");
    private static final Pattern PUBLIC_TYPE =
            Pattern.compile("public\\s+(?:final\\s+)?(?:class|interface|enum|record)\\s+(\\w+)");

    /**
     * The snippets we compile live in the unnamed module, so javac resolves their types through
     * {@link javax.tools.StandardLocation#CLASS_PATH}. When these tests run on the module path,
     * {@code java.class.path} is near empty, and javac sees nothing. Rebuild the class path from
     * the module graph we are running in, so the compiler and the test agree on every type.
     */
    private static List<Path> compileClasspath() {
        return Stream.concat(resolvedModulePaths(), classPathProperty())
                .distinct()
                .toList();
    }

    private static Stream<Path> resolvedModulePaths() {
        return Optional.ofNullable(SessionsImpl.class.getModule().getLayer())
                .orElseGet(ModuleLayer::boot)
                .configuration()
                .modules()
                .stream()
                .map(ResolvedModule::reference)
                .map(ModuleReference::location)
                .flatMap(Optional::stream)
                .filter(uri -> "file".equals(uri.getScheme()))
                .map(Path::of);
    }

    private static Stream<Path> classPathProperty() {
        return Arrays.stream(Optional.ofNullable(System.getProperty("java.class.path"))
                        .orElse("")
                        .split(File.pathSeparator))
                .filter(entry -> !entry.isBlank())
                .map(Path::of);
    }

    private static Path tmp() {
        try {
            return Files.createTempDirectory(UUID.randomUUID().toString());
        } catch (Exception e) {
            throw new RuntimeException("Failed to create temp dir", e);
        }
    }

    private static Path createTemp(Path tempDirectory, String subDir) {
        var resolved = tempDirectory.resolve(subDir);
        try {
            return Files.createDirectories(resolved);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create temp dir " + resolved, e);
        }
    }

    private static void copySources(Path srcDir, Path srcOut) {
        try (var sourceWalk = Files.walk(srcDir)) {
            sourceWalk.filter(Files::isRegularFile).forEach(sourcePath -> {
                var target = srcOut.resolve(srcDir.relativize(sourcePath));
                try {
                    Files.createDirectories(target.getParent());
                    Files.copy(sourcePath, target, REPLACE_EXISTING);
                } catch (Exception e) {
                    throw new IllegalStateException("Could not copy " + sourcePath + " to " + target, e);
                }
            });
        } catch (Exception e) {
            throw new IllegalStateException("Could not copy sources", e);
        }
    }

    private static String derive(String source) {
        var lines = source.lines().map(String::trim).filter(s -> !s.isEmpty()).toList();
        var packageName = partName(lines, "package ", ';');
        var className = partName(lines, "public record ", '(')
                .or(() -> partName(lines, "record ", '('))
                .orElseThrow(() -> new IllegalStateException("No record class could be parsed"));
        return packageName.map(pn -> "%s.%s".formatted(pn, className)).orElse(className);
    }

    /// @param source Source with a package and one public type
    /// @return Path of the source file
    private static String typeFile(String source) {
        var lines = source.lines().map(String::trim).filter(s -> !s.isEmpty()).toList();
        var packageName = partName(lines, "package ", ';')
                .orElseThrow(() -> new IllegalStateException("No package in " + source));
        var typeName = lines.stream()
                .map(PUBLIC_TYPE::matcher)
                .filter(Matcher::lookingAt)
                .map(matcher -> matcher.group(1))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No public type in " + source));
        return packageName.replace('.', '/') + "/" + typeName + ".java";
    }

    private static Optional<String> partName(List<String> lines, String prefix, char stop) {
        return lines.stream()
                .filter(line -> line.startsWith(prefix))
                .map(line -> line.substring(prefix.length()).trim())
                .map(suffix -> suffix.substring(0, suffix.indexOf(stop)))
                .findFirst();
    }

    private static URL url(Path classOut) {
        try {
            return classOut.toUri().toURL();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create URL for class output: " + classOut, e);
        }
    }

    private static Path writeSource(Path srcDir, String file, String source) {
        var srcFile = srcDir.resolve(file);
        try {
            Files.createDirectories(srcFile.getParent());
        } catch (Exception e) {
            throw new IllegalStateException("Failed to write source file: " + file, e);
        }
        try {
            return Files.writeString(srcFile, source);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to write source file: " + file, e);
        }
    }

    record SessionImpl(
            String fqName,
            String generatedSource,
            Path generatedDir,
            Path classesDir,
            ClassLoader classLoader,
            Exception compileError)
            implements Session {
        @Override
        public Object read(String json) {
            RecordReader<String, ?> reader = rwMethod(JsonRW.class, "jsonStringReader");
            return type().cast(reader.read(json));
        }

        @Override
        public String write(Object object) {
            RecordWriter<String, Record, StringBuilder> writer = rwMethod(JsonRW.class, "jsonStringWriter");
            return writer.write((Record) type().cast(object)).toString();
        }

        @Override
        public Object readCsv(String csv) {
            RecordReader<String, ?> reader = rwMethod(CsvRW.class, "csvReader");
            return type().cast(reader.read(csv));
        }

        @SuppressWarnings("unchecked")
        @Override
        public String writeCsv(Object object) {
            return ((CsvRW<Record>) rw()).csvString(List.of((Record) type().cast(object)));
        }

        @Override
        public Optional<Path> packageDir() {
            return Arrays.stream(generatedSource.split("\n"))
                    .flatMap(line -> Stream.of(PACKAGE.matcher(line))
                            .filter(Matcher::matches)
                            .map(matcher -> matcher.group(1))
                            .map(packidge -> packidge.replace('.', '/'))
                            .map(Path::of))
                    .findFirst();
        }

        @Override
        public List<Path> generatedFiles() {
            try (var list = Files.walk(generatedDir)) {
                return list.filter(Files::isRegularFile)
                        .filter(path -> path.getFileName().toString().endsWith(".java"))
                        .toList();
            } catch (Exception e) {
                throw new IllegalStateException("Failed to list generated files in " + generatedDir, e);
            }
        }

        @Override
        public Path generatedFile(Path path) {
            return generatedDir.relativize(path);
        }

        @Override
        public Class<?> type() {
            try {
                return classLoader.loadClass(fqName);
            } catch (Exception e) {
                throw new IllegalStateException("Could not find " + fqName, e);
            }
        }

        @SuppressWarnings("unchecked")
        private <T> T rwMethod(Class<?> rwType, String methodName) {
            var rw = rw();
            Method method;
            try {
                method = rwType.getMethod(methodName);
            } catch (Exception e) {
                throw new IllegalStateException("Failed to get method `" + methodName + "`", e);
            }
            try {
                return (T) method.invoke(rw);
            } catch (Exception e) {
                throw new IllegalStateException("Failed to get method `" + methodName + "`", e);
            }
        }

        private Object rw() {
            Class<?> rwClass;
            try {
                rwClass = classLoader.loadClass(fqName + "RW");
            } catch (Exception e) {
                throw new IllegalStateException("Failed to load RW class", e);
            }
            Field instanceField;
            try {
                instanceField = rwClass.getField("INSTANCE");
            } catch (Exception e) {
                throw new IllegalStateException("Failed to get RW instance field", e);
            }
            try {
                return instanceField.get(null);
            } catch (Exception e) {
                throw new IllegalStateException("Failed to get rw " + instanceField, e);
            }
        }
    }
}
