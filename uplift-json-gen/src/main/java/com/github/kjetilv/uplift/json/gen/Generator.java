package com.github.kjetilv.uplift.json.gen;

import static com.github.kjetilv.uplift.json.gen.Names.flatName;
import static com.github.kjetilv.uplift.json.gen.Names.qualified;
import static com.github.kjetilv.uplift.json.gen.Names.quoted;
import static com.github.kjetilv.uplift.json.gen.Names.relativeName;
import static com.github.kjetilv.uplift.json.gen.Names.upcased;
import static com.github.kjetilv.uplift.json.gen.SourceTypes.render;

import module java.base;
import module java.compiler;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.FieldEvents;
import com.github.kjetilv.uplift.json.MapWriter;
import com.github.kjetilv.uplift.json.ObjectWriter;
import com.github.kjetilv.uplift.json.anno.CsvRecord;
import com.github.kjetilv.uplift.json.anno.JsonRecord;
import com.github.kjetilv.uplift.json.callbacks.MapCallbacks;
import com.github.kjetilv.uplift.json.rw.CsvRW;
import com.github.kjetilv.uplift.json.rw.JsonRW;
import javax.lang.model.type.TypeKind;

/// Generates the sources for one record type. All types in generated code are fully qualified, so
/// generated sources need no imports, and cannot conflict with user types.
final class Generator {
    private final TypeElement jsonRecord;
    private final PackageElement jsonRecordPackage;
    private final Provenance provenance;
    private final Function<String, JavaFileObject> fileForName;
    private final GenUtils utils;
    private final List<RecordAttribute> attributes;
    private final String recordName;

    Generator(
            TypeElement jsonRecord,
            PackageElement jsonRecordPackage,
            Provenance provenance,
            Function<String, JavaFileObject> fileForName,
            GenUtils utils) {
        this.jsonRecord = Objects.requireNonNull(jsonRecord, "jsonRecord");
        this.jsonRecordPackage = Objects.requireNonNull(jsonRecordPackage, "jsonRecordPackage");
        this.provenance = provenance;
        this.fileForName = Objects.requireNonNull(fileForName, "fileForName");
        this.utils = Objects.requireNonNull(utils, "utils");
        this.attributes =
                jsonRecord.getRecordComponents().stream().map(utils::attribute).toList();
        this.recordName = relativeName(jsonRecord);
    }

    void write() {
        if (isCsv()) {
            csvViolation().ifPresent(violation -> {
                throw violation;
            });
        }
        if (isRoot()) {
            write(factoryClass(), rwSource());
        }
        write(writerClass(), writerSource());
        write(builderClass(), builderSource());
        write(callbacksClass(), callbacksSource());
    }

    /// The class implements [JsonRW] for a root [JsonRecord], and [CsvRW] for a [CsvRecord]. Both declare
    /// `callbacks()` and `objectWriter()`. Both also have a default `callbacks(Consumer)`. The class always overrides
    /// it, because a class that implements both interfaces must choose one of the two defaults.
    private String rwSource() {
        var interfaces = Stream.of(
                        Optional.of(name(JsonRW.class)).filter(_ -> isJsonRoot()),
                        Optional.of(name(CsvRW.class)).filter(_ -> isCsv()))
                .flatMap(Optional::stream)
                .map(type -> type + "<" + recordName + ">")
                .toList();
        var instanceType = interfaces.size() == 1 ? interfaces.getFirst() : factoryClass();
        var callbacksMethod = """

                @Override
                public %1$s callbacks(%2$s<%3$s> onDone) {
                    return %4$s.create(onDone);
                }
            """.formatted(name(Callbacks.class), name(Consumer.class), recordName, callbacksClass());
        var writerMethod = """

                @Override
                public %1$s<%2$s> objectWriter() {
                    return new %3$s();
                }
            """.formatted(name(ObjectWriter.class), recordName, writerClass());
        return header("Reading and writing")
                + """
                public final class %1$s implements %2$s {

                    public static final %3$s INSTANCE = new %1$s();

                    @Override
                    public %4$s<%5$s<%6$s>, %7$s> callbacks() {
                        return %8$s::create;
                    }
                %9$s%10$s
                    private %1$s() {
                    }
                }
                """.formatted(
                                factoryClass(),
                                String.join(", ", interfaces),
                                instanceType,
                                name(Function.class),
                                name(Consumer.class),
                                recordName,
                                name(Callbacks.class),
                                callbacksClass(),
                                callbacksMethod,
                                writerMethod);
    }

    /// A CSV record has single values, and nested records with single values. The values of nested records are
    /// columns of their own, so all columns must have different names, and a record cannot contain itself. A map, a
    /// list or an array has no CSV form.
    ///
    /// @return An error for the first violation, if any
    private Optional<GenException> csvViolation() {
        try {
            var columns = csvColumns(attributes, List.of(jsonRecord));
            return columns.stream()
                    .filter(column -> columns.stream()
                                    .filter(other -> other.jsonName().equals(column.jsonName()))
                                    .count()
                            > 1)
                    .reduce((_, second) -> second)
                    .map(column -> new GenException(
                            column.element(),
                            "@" + CsvRecord.class.getSimpleName() + " has more than one column named `"
                                    + column.jsonName() + "`"));
        } catch (GenException e) {
            return Optional.of(e);
        }
    }

    /// @param attributes Attributes of a record
    /// @param path Record types from the CSV record to this record
    /// @return Attributes with single values, with the attributes of nested records in their place
    private List<RecordAttribute> csvColumns(List<RecordAttribute> attributes, List<TypeElement> path) {
        return attributes.stream()
                .flatMap(attribute -> {
                    if (attribute.cardinality() != RecordAttribute.Cardinality.SINGLE
                            || attribute.kind() == RecordAttribute.Kind.MAP) {
                        throw new GenException(
                                attribute.element(),
                                "@" + CsvRecord.class.getSimpleName() + " requires single values, `"
                                        + attribute.javaName() + "` is " + description(attribute));
                    }
                    if (attribute.kind() != RecordAttribute.Kind.RECORD) {
                        return Stream.of(attribute);
                    }
                    var type = utils.typeElement(attribute.componentType());
                    if (path.contains(type)) {
                        throw new GenException(
                                attribute.element(),
                                "@" + CsvRecord.class.getSimpleName() + " cannot have `" + attribute.javaName()
                                        + "`, its record type contains itself");
                    }
                    var nested = type.getRecordComponents().stream()
                            .map(utils::attribute)
                            .toList();
                    return csvColumns(
                            nested,
                            Stream.concat(path.stream(), Stream.of(type)).toList())
                            .stream();
                })
                .toList();
    }

    private String writerSource() {
        var calls = attributes.stream()
                .map(attribute -> "\n            ." + writeCall(attribute))
                .collect(Collectors.joining());
        return header("Writer for")
                + """
                final class %1$s extends %2$s<%3$s> {

                    @Override
                    protected %4$s doWrite(%3$s object, %4$s events) {
                        return events%5$s;
                    }
                %6$s}
                """.formatted(
                                writerClass(),
                                name(AbstractObjectWriter.class),
                                recordName,
                                name(FieldEvents.class),
                                calls,
                                writeNullMethod());
    }

    /// Only records with single values can write a null object as fields, see [ObjectWriter#writeNull].
    private String writeNullMethod() {
        if (!attributes.stream()
                .allMatch(attribute -> attribute.cardinality() == RecordAttribute.Cardinality.SINGLE
                        && attribute.kind() != RecordAttribute.Kind.MAP)) {
            return "";
        }
        var calls = attributes.stream()
                .map(attribute -> "\n            ."
                        + (attribute.kind() == RecordAttribute.Kind.RECORD
                                ? "object(%s, null, new %s())"
                                        .formatted(
                                                quoted(attribute.jsonName()),
                                                generatedClass(attribute.componentType(), "_Writer"))
                                : "value(%s, null)".formatted(quoted(attribute.jsonName()))))
                .collect(Collectors.joining());
        return """

                @Override
                public %1$s writeNull(%1$s events) {
                    return events%2$s;
                }
            """.formatted(name(FieldEvents.class), calls);
    }

    private String builderSource() {
        var members = attributes.stream().map(this::builderMembers).collect(Collectors.joining());
        var arguments = attributes.stream()
                .map(attribute -> "            " + constructorArgument(attribute))
                .collect(Collectors.joining(",\n"));
        var converters = attributes.stream()
                .filter(RecordAttribute::isPrimitiveArray)
                .map(attribute -> attribute.componentType().getKind())
                .distinct()
                .map(this::converter)
                .collect(Collectors.joining());
        return header("Builder for")
                + """
                final class %1$s implements %2$s<%3$s> {

                    static %1$s create() {
                        return new %1$s();
                    }

                    private %1$s() {
                    }
                %4$s
                    @Override
                    public %3$s get() {
                        return new %3$s(
                %5$s
                        );
                    }
                %6$s}
                """.formatted(builderClass(), name(Supplier.class), recordName, members, arguments, converters);
    }

    private String callbacksSource() {
        var registrations =
                attributes.stream().map(attribute -> "        PRESETS." + callbackRegistration(attribute) + ";");
        var subs = attributes.stream()
                .filter(RecordAttribute::isRecord)
                .map(attribute -> generatedClass(attribute.componentType(), "_Callbacks"))
                .distinct()
                .map(callbacksClass -> "        PRESETS.sub(" + callbacksClass + ".PRESETS);");
        var buildTokens = Stream.of("        PRESETS.buildTokens();").filter(_ -> isRoot());
        var initializers = Stream.of(registrations, subs, buildTokens)
                .flatMap(Function.identity())
                .collect(Collectors.joining("\n"));
        return header("Callbacks for")
                + """
                final class %1$s {

                    static %2$s<%3$s, %4$s> create(%5$s<%4$s> onDone) {
                        return create(null, onDone);
                    }

                    static %2$s<%3$s, %4$s> create(%6$s parent, %5$s<%4$s> onDone) {
                        return new %2$s<>(
                            %3$s::create,
                            parent,
                            PRESETS.getNumbers(),
                            PRESETS.getStrings(),
                            PRESETS.getBooleans(),
                            PRESETS.getObjects(),
                            onDone,
                            PRESETS.getTokenResolver()
                        );
                    }

                    static final %7$s<%3$s, %4$s> PRESETS;

                    static {
                        PRESETS = new %7$s<>(%8$s.class);
                %9$s
                    }
                }
                """.formatted(
                                callbacksClass(),
                                name(PresetCallbacks.class),
                                builderClass(),
                                recordName,
                                name(Consumer.class),
                                name(Callbacks.class),
                                name(PresetCallbacksInitializer.class),
                                jsonRecord.getQualifiedName(),
                                initializers);
    }

    private String header(String description) {
        var packageDeclaration =
                jsonRecordPackage.isUnnamed() ? "" : "package " + jsonRecordPackage.getQualifiedName() + ";\n\n";
        var generatedBy = provenance == null
                ? "Generated using uplift"
                : "Generated at " + provenance.timestamp() + " by " + provenance.user() + " using uplift";
        var date = provenance == null ? "" : "\n    date = " + quoted(provenance.timestamp()) + ",";
        return packageDeclaration
                + """
                /// %1$s [%2$s]
                ///
                /// %3$s
                @%4$s(
                    value = %5$s,%6$s
                    comments = %7$s
                )
                """.formatted(
                                description,
                                recordName,
                                generatedBy,
                                name(Generated.class),
                                quoted(name(JsonRecordProcessor.class)),
                                date,
                                quoted(description + " " + recordName));
    }

    private String callbackRegistration(RecordAttribute attribute) {
        var jsonName = quoted(attribute.jsonName());
        return switch (attribute.kind()) {
            case VALUE ->
                "on%s(%s, %s::%s)".formatted(attribute.callbackEvent(), jsonName, builderClass(), attribute.mutator());
            case ENUM ->
                "onEnum(%s, %s::valueOf, %s::%s)"
                        .formatted(jsonName, render(attribute.componentType()), builderClass(), attribute.mutator());
            case RECORD ->
                "onObject(%s, (callbacks, builder) -> %s.create(callbacks, builder::%s))"
                        .formatted(
                                jsonName, generatedClass(attribute.componentType(), "_Callbacks"), attribute.mutator());
            case MAP ->
                "onObject(%s, (callbacks, builder) -> %s.create(callbacks, builder::%s))"
                        .formatted(jsonName, name(MapCallbacks.class), attribute.mutator());
        };
    }

    private String writeCall(RecordAttribute attribute) {
        var writer = switch (attribute.kind()) {
            case MAP -> ", new " + name(MapWriter.class) + "()";
            case RECORD -> ", new " + generatedClass(attribute.componentType(), "_Writer") + "()";
            case VALUE, ENUM -> attribute.requiresConversion() ? ", this::value" : "";
        };
        return "%s(%s, object.%s()%s)"
                .formatted(attribute.fieldEvent(), quoted(attribute.jsonName()), attribute.javaName(), writer);
    }

    private String builderMembers(RecordAttribute attribute) {
        return switch (attribute.cardinality()) {
            case SINGLE ->
                """

                    private %1$s %2$s;

                    void %3$s(%1$s %2$s) {
                        this.%2$s = %2$s;
                    }
                """.formatted(render(attribute.element().asType()), attribute.javaName(), attribute.setter());
            case LIST, ARRAY ->
                """

                    private %1$s<%2$s> %3$s;

                    void %4$s(%5$s %6$s) {
                        if (this.%3$s == null) {
                            this.%3$s = new %7$s<>();
                        }
                        this.%3$s.add(%6$s);
                    }
                """.formatted(
                                name(List.class),
                                utils.boxedName(attribute.componentType()),
                                attribute.javaName(),
                                attribute.adder(),
                                render(attribute.componentType()),
                                attribute.singularName(),
                                name(ArrayList.class));
        };
    }

    private String converter(TypeKind primitiveKind) {
        return """

                private static %1$s[] %2$s(%3$s<%4$s> list) {
                    var result = new %1$s[list.size()];
                    var i = 0;
                    for (%4$s value : list) {
                        result[i++] = value;
                    }
                    return result;
                }
            """.formatted(
                        primitiveName(primitiveKind),
                        converterName(primitiveKind),
                        name(List.class),
                        utils.boxedName(primitiveKind));
    }

    /// @return true iff the record gets a reader and writer class, and its own token table
    private boolean isRoot() {
        return isJsonRoot() || isCsv();
    }

    private boolean isJsonRoot() {
        var annotation = jsonRecord.getAnnotation(JsonRecord.class);
        return annotation != null && annotation.root();
    }

    private boolean isCsv() {
        return jsonRecord.getAnnotation(CsvRecord.class) != null;
    }

    private void write(String className, String source) {
        var name = qualified(jsonRecordPackage, className);
        try (var writer = fileForName.apply(name).openWriter()) {
            writer.write(source);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write " + name, e);
        }
    }

    /// @return Name of the reader and writer class, from [JsonRecord#factoryClass()] or
    ///     [CsvRecord#factoryClass()], or the default
    /// @throws GenException If the two annotations give different names
    private String factoryClass() {
        var names = Stream.of(
                        Optional.ofNullable(jsonRecord.getAnnotation(JsonRecord.class))
                                .map(JsonRecord::factoryClass),
                        Optional.ofNullable(jsonRecord.getAnnotation(CsvRecord.class))
                                .map(CsvRecord::factoryClass))
                .flatMap(Optional::stream)
                .filter(name -> !name.isBlank())
                .distinct()
                .toList();
        if (names.size() > 1) {
            throw new GenException(
                    jsonRecord,
                    "@" + JsonRecord.class.getSimpleName() + " and @" + CsvRecord.class.getSimpleName()
                            + " give different factory classes: " + String.join(", ", names));
        }
        return names.isEmpty() ? jsonRecord.getSimpleName() + DEFAULT_FACTORY_SUFFIX : names.getFirst();
    }

    private String writerClass() {
        return flatName(jsonRecord) + "_Writer";
    }

    private String builderClass() {
        return flatName(jsonRecord) + "_Builder";
    }

    private String callbacksClass() {
        return flatName(jsonRecord) + "_Callbacks";
    }

    /// @param recordType Another record type
    /// @param suffix Suffix of the generated class
    /// @return Qualified name of a class generated for the other record type
    private String generatedClass(TypeMirror recordType, String suffix) {
        var typeElement = utils.typeElement(recordType);
        return qualified(utils.packageOf(typeElement), flatName(typeElement) + suffix);
    }

    private static final String DEFAULT_FACTORY_SUFFIX = "RW";

    private static String constructorArgument(RecordAttribute attribute) {
        var name = attribute.javaName();
        if (attribute.cardinality() != RecordAttribute.Cardinality.ARRAY) {
            return name;
        }
        var conversion = attribute.isPrimitiveArray()
                ? converterName(attribute.componentType().getKind()) + "(" + name + ")"
                : name + ".toArray(" + render(attribute.componentType()) + "[]::new)";
        return name + " == null ? null : " + conversion;
    }

    /// @return What a component is, if it is not a single value
    private static String description(RecordAttribute attribute) {
        return switch (attribute.cardinality()) {
            case LIST -> "a list";
            case ARRAY -> "an array";
            case SINGLE -> attribute.kind() == RecordAttribute.Kind.MAP ? "a map" : "a record";
        };
    }

    private static String name(Class<?> type) {
        return type.getCanonicalName();
    }

    private static String primitiveName(TypeKind primitiveKind) {
        return primitiveKind.name().toLowerCase(Locale.ROOT);
    }

    private static String converterName(TypeKind primitiveKind) {
        return "to" + upcased(primitiveName(primitiveKind)) + "Array";
    }

    /// Origin of generated code, written to the generated sources
    ///
    /// @param timestamp Time of generation
    /// @param user Name of user
    record Provenance(String timestamp, String user) {}

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + jsonRecord.getQualifiedName() + "]";
    }
}
