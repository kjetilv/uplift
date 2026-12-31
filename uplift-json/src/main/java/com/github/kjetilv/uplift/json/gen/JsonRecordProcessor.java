package com.github.kjetilv.uplift.json.gen;

import static com.github.kjetilv.uplift.json.gen.JsonRecordProcessor.*;

import module java.base;

import com.github.kjetilv.uplift.json.anno.CsvRecord;
import com.github.kjetilv.uplift.json.anno.JsonRecord;
import com.github.kjetilv.uplift.json.gen.Generator.GenTarget;
import com.github.kjetilv.uplift.json.gen.Generator.Provenance;
import java.util.Map.Entry;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.annotation.processing.SupportedOptions;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.TypeElement;
import javax.tools.Diagnostic;
import javax.tools.Diagnostic.Kind;
import javax.tools.JavaFileObject;

// Class imports, because maven-compiler-plugin 3.14.0 fails on module imports

/// Generates readers and writers for records annotated with [JsonRecord] or [CsvRecord], and for records nested
/// in them.
@SupportedAnnotationTypes("com.github.kjetilv.uplift.json.anno.*")
@SupportedOptions({REPRODUCIBLE, DECORATE})
public final class JsonRecordProcessor extends AbstractProcessor {
    /// Processor option. If `true`, the default, generated sources carry no timestamp and no user name. Set to `false`
    /// to write them.
    public static final String REPRODUCIBLE = "uplift.json.gen.reproducible";
    /// Processor option. If `true`, the default, generated sources are laid over a canvas of comments, to discourage
    /// editing. Set to `false` for plain sources.
    public static final String DECORATE = "uplift.json.gen.decorate";
    private GenUtils genUtils;

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public synchronized void init(ProcessingEnvironment processingEnv) {
        super.init(processingEnv);
        this.genUtils = new GenUtils(processingEnv.getTypeUtils(), processingEnv.getElementUtils());
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        var annotated = Stream.of(JsonRecord.class, CsvRecord.class)
                .map(roundEnv::getElementsAnnotatedWith)
                .flatMap(Set::stream)
                .distinct()
                .toList();
        if (annotated.isEmpty()) {
            return false;
        }
        var nonRecords = annotated.stream()
                .filter(element -> element.getKind() != ElementKind.RECORD)
                .toList();
        if (!nonRecords.isEmpty()) {
            nonRecords.forEach(element -> error(
                    annotationNames(element) + " requires a record, " + element.getSimpleName() + " is of kind "
                            + element.getKind(),
                    element));
            return true;
        }
        if (annotated.stream().noneMatch(JsonRecordProcessor::isRoot)) {
            annotated.forEach(element -> error("None of " + annotated.size() + " annotated types are roots", element));
            return true;
        }
        var provenance = provenance();
        var generatedPaths = annotated.stream()
                .map(TypeElement.class::cast)
                .flatMap(JsonRecordProcessor::withNestedRecords)
                .distinct()
                .map(jsonRecord -> generate(jsonRecord, provenance.orElse(null)))
                .map(Map::entrySet)
                .flatMap(Set::stream)
                .collect(Collectors.groupingBy(Entry::getKey));
        if (generatedPaths.isEmpty() || generatedPaths.values().stream().allMatch(List::isEmpty)) {
            warn("No source files were generated for " + annotated.size() + " elements");
        } else {
            var fileCount =
                    generatedPaths.values().stream().mapToInt(List::size).sum();
            var commonPath = Paths.longestCommonPrefix(generatedPaths.values().stream()
                            .flatMap(Collection::stream)
                            .map(Entry::getValue)
                            .map(Path::normalize))
                    .map(Path::toString)
                    .orElse("<no common path>");
            info("Generated %d files in %s".formatted(fileCount, commonPath));
        }
        return true;
    }

    private Map<GenTarget, Path> generate(TypeElement jsonRecord, Provenance provenance) {
        try {
            return new Generator(
                            jsonRecord,
                            genUtils.packageOf(jsonRecord),
                            provenance,
                            decorate(),
                            name -> sourceFile(name, jsonRecord),
                            genUtils)
                    .generate();
        } catch (Exception e) {
            var element = e instanceof GenException ge ? ge.element() : jsonRecord;
            error("Failed to generate code for " + jsonRecord.getQualifiedName() + ": " + e, element);
            return Map.of();
        }
    }

    private JavaFileObject sourceFile(String name, Element origin) {
        try {
            return processingEnv.getFiler().createSourceFile(name, origin);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create source file " + name, e);
        }
    }

    private void error(String message, Element element) {
        processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR, message, element);
    }

    private void warn(String message) {
        processingEnv.getMessager().printMessage(Kind.WARNING, message);
    }

    private void info(String message) {
        processingEnv.getMessager().printMessage(Kind.NOTE, message);
    }

    private boolean decorate() {
        return enabled(DECORATE);
    }

    /// @param option Processor option
    /// @return False if the option is `false`, else true
    private boolean enabled(String option) {
        return !"false".equalsIgnoreCase(processingEnv.getOptions().get(option));
    }

    private Optional<Generator.Provenance> provenance() {
        return enabled(REPRODUCIBLE)
                ? Optional.empty()
                : Optional.of(new Generator.Provenance(time(), System.getProperty("user.name")));
    }

    /// @return true iff the element is a root [JsonRecord], or a [CsvRecord]
    private static boolean isRoot(Element element) {
        var annotation = element.getAnnotation(JsonRecord.class);
        return annotation != null && annotation.root() || element.getAnnotation(CsvRecord.class) != null;
    }

    private static String annotationNames(Element element) {
        return Stream.of(JsonRecord.class, CsvRecord.class)
                .filter(type -> element.getAnnotation(type) != null)
                .map(type -> "@" + type.getSimpleName())
                .collect(Collectors.joining(" and "));
    }

    private static Stream<TypeElement> withNestedRecords(TypeElement typeElement) {
        return Stream.concat(
                Stream.of(typeElement),
                typeElement.getEnclosedElements().stream()
                        .filter(element -> element.getKind() == ElementKind.RECORD)
                        .map(TypeElement.class::cast)
                        .flatMap(JsonRecordProcessor::withNestedRecords));
    }

    private static String time() {
        return Instant.now()
                .truncatedTo(ChronoUnit.SECONDS)
                .atZone(ZoneId.of("Z"))
                .format(DateTimeFormatter.ISO_DATE_TIME);
    }
}
