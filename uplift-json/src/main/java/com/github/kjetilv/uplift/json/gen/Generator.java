package com.github.kjetilv.uplift.json.gen;

import static com.github.kjetilv.uplift.json.gen.Names.flatName;
import static com.github.kjetilv.uplift.json.gen.Names.qualified;
import static com.github.kjetilv.uplift.json.gen.Names.quoted;
import static com.github.kjetilv.uplift.json.gen.Names.relativeName;
import static com.github.kjetilv.uplift.json.gen.Names.upcased;

import module java.base;
import module java.compiler;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.MapWriter;
import com.github.kjetilv.uplift.json.anno.CsvRecord;
import com.github.kjetilv.uplift.json.anno.JsonRecord;
import com.github.kjetilv.uplift.json.callbacks.MapCallbacks;
import com.github.kjetilv.uplift.json.io.FieldEvents;
import com.github.kjetilv.uplift.json.io.ObjectWriter;
import com.github.kjetilv.uplift.json.runtime.AbstractObjectWriter;
import com.github.kjetilv.uplift.json.runtime.PresetCallbacks;
import com.github.kjetilv.uplift.json.runtime.PresetCallbacksInitializer;
import com.github.kjetilv.uplift.json.rw.CsvRW;
import com.github.kjetilv.uplift.json.rw.JsonRW;
import javax.lang.model.type.TypeKind;

/// Generates the sources for one record type. Each source is built as [Code], with references to the types it uses.
/// [Imports] resolves the references when the source is written: a type gets an import, or keeps its qualified name
/// if its simple name conflicts with another type.
final class Generator {
    private final TypeElement jsonRecord;
    private final PackageElement jsonRecordPackage;
    private final Provenance provenance;
    private final boolean decorate;
    private final Function<String, JavaFileObject> fileForName;
    private final GenUtils utils;
    private final List<RecordAttribute> attributes;
    private final String recordName;

    Generator(
            TypeElement jsonRecord,
            PackageElement jsonRecordPackage,
            Provenance provenance,
            boolean decorate,
            Function<String, JavaFileObject> fileForName,
            GenUtils utils) {
        this.jsonRecord = Objects.requireNonNull(jsonRecord, "jsonRecord");
        this.jsonRecordPackage = Objects.requireNonNull(jsonRecordPackage, "jsonRecordPackage");
        this.provenance = provenance;
        this.decorate = decorate;
        this.fileForName = Objects.requireNonNull(fileForName, "fileForName");
        this.utils = Objects.requireNonNull(utils, "utils");
        this.attributes =
                jsonRecord.getRecordComponents().stream().map(utils::attribute).toList();
        this.recordName = relativeName(jsonRecord);
    }

    Map<GenTarget, Path> generate() {
        if (isCsv()) {
            csvViolation().ifPresent(violation -> {
                throw violation;
            });
        }
        Map<GenTarget, Path> paths = new HashMap<>();
        if (isRoot()) {
            paths.put(GenTarget.RW, write(factoryClass(), rwSource()));
        }
        paths.putAll(Map.of(
                GenTarget.WRITER, write(writerClass(), writerSource()),
                GenTarget.BUILDER, write(builderClass(), builderSource()),
                GenTarget.CALLBACKS, write(callbacksClass(), callbacksSource())));
        return paths;
    }

    /// The class implements [JsonRW] for a root [JsonRecord], and [CsvRW] for a [CsvRecord]. Both declare
    /// `callbacks()` and `objectWriter()`. Both also have a default `callbacks(Consumer)`. The class always overrides
    /// it, because a class that implements both interfaces must choose one of the two defaults.
    ///
    /// Both also have a default `read(Map, Consumer)`. A class that implements both uses the one from [JsonRW], so that
    /// nested maps give nested records.
    private Code rwSource() {
        var interfaces = Stream.of(
                        Optional.of(JsonRW.class).filter(_ -> isJsonRoot()),
                        Optional.of(CsvRW.class).filter(_ -> isCsv()))
                .flatMap(Optional::stream)
                .map(type -> Code.format("%s<%s>", type, recordName))
                .toList();
        var instanceType = interfaces.size() == 1 ? interfaces.getFirst() : Code.text(factoryClass());
        var callbacksMethod =
                Code.format("""

                        @%5$s
                        public %1$s callbacks(%2$s<%3$s> onDone) {
                            return %4$s.create(onDone);
                        }
                    """, Callbacks.class, Consumer.class, recordName, callbacksClass(), Override.class);
        var writerMethod = Code.format("""

                @%4$s
                public %1$s<%2$s> objectWriter() {
                    return new %3$s();
                }
            """, ObjectWriter.class, recordName, writerClass(), Override.class);
        var readMethod = isJsonRoot() && isCsv()
                ? Code.format("""

                        @%5$s
                        public <K, V> void read(%1$s<K, V> map, %2$s<%3$s> set) {
                            %4$s.super.read(map, set);
                        }
                    """, Map.class, Consumer.class, recordName, JsonRW.class, Override.class)
                : Code.text("");
        return Code.concat(
                resolveHeader("Reading and writing"),
                Code.format(
                        """
                        public final class %1$s implements %2$s {

                            public static final %3$s INSTANCE = new %1$s();

                            @%11$s
                            public %4$s<%5$s<%6$s>, %7$s> callbacks() {
                                return %8$s::create;
                            }
                        %9$s%10$s%12$s
                            private %1$s() {
                            }
                        }
                        """,
                        factoryClass(),
                        interfaces.stream().collect(Code.joining(", ")),
                        instanceType,
                        Function.class,
                        Consumer.class,
                        recordName,
                        Callbacks.class,
                        callbacksClass(),
                        callbacksMethod,
                        writerMethod,
                        Override.class,
                        readMethod));
    }

    private Code resolveHeader(String purpose) {
        return provenance == null ? simpleHeader(purpose) : header(purpose, provenance);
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

    private Code writerSource() {
        var calls = attributes.stream()
                .map(attribute -> Code.format("\n            .%s", writeCall(attribute)))
                .collect(Code.joining(""));
        return Code.concat(
                resolveHeader("Writer for"),
                Code.format(
                        """
                        final class %1$s extends %2$s<%3$s> {

                            @%7$s
                            protected %4$s doWrite(%3$s object, %4$s events) {
                                return events%5$s;
                            }
                        %6$s}
                        """,
                        writerClass(),
                        AbstractObjectWriter.class,
                        recordName,
                        FieldEvents.class,
                        calls,
                        writeNullMethod(),
                        Override.class));
    }

    /// Only records with single values can write a null object as fields, see [ObjectWriter#writeNull].
    private Code writeNullMethod() {
        if (!attributes.stream()
                .allMatch(attribute -> attribute.cardinality() == RecordAttribute.Cardinality.SINGLE
                        && attribute.kind() != RecordAttribute.Kind.MAP)) {
            return Code.EMPTY;
        }
        var calls = attributes.stream()
                .map(attribute -> attribute.kind() == RecordAttribute.Kind.RECORD
                        ? Code.format(
                                "\n            .object(%s, null, new %s())",
                                quoted(attribute.jsonName()),
                                generatedClass(attribute.componentType(), GenTarget.WRITER.suffix))
                        : Code.format("\n            .value(%s, null)", quoted(attribute.jsonName())))
                .collect(Code.joining(""));
        return Code.format("""

                @%3$s
                public %1$s writeNull(%1$s events) {
                    return events%2$s;
                }
            """, FieldEvents.class, calls, Override.class);
    }

    private Code builderSource() {
        var members = attributes.stream().map(this::builderMembers).collect(Code.joining(""));
        var arguments = attributes.stream()
                .map(attribute -> Code.format("            %s", constructorArgument(attribute)))
                .collect(Code.joining(",\n"));
        var converters = attributes.stream()
                .filter(RecordAttribute::isPrimitiveArray)
                .map(attribute -> attribute.componentType().getKind())
                .distinct()
                .map(this::converter)
                .collect(Code.joining(""));
        return Code.concat(
                resolveHeader("Builder for"),
                Code.format(
                        """
                        final class %1$s implements %2$s<%3$s> {

                            static %1$s create() {
                                return new %1$s();
                            }

                            private %1$s() {
                            }
                        %4$s
                            @%7$s
                            public %3$s get() {
                                return new %3$s(
                        %5$s
                                );
                            }
                        %6$s}
                        """,
                        builderClass(), Supplier.class, recordName, members, arguments, converters, Override.class));
    }

    private Code callbacksSource() {
        var registrations = attributes.stream()
                .map(attribute -> Code.format("        PRESETS.%s;", callbackRegistration(attribute)));
        var subs = attributes.stream()
                .filter(RecordAttribute::isRecord)
                .map(attribute -> generatedClass(attribute.componentType(), GenTarget.CALLBACKS.suffix))
                .distinct()
                .map(callbacksClass -> Code.format("        PRESETS.sub(%s.PRESETS);", callbacksClass));
        var buildTokens = Stream.of(Code.text("        PRESETS.buildTokens();")).filter(_ -> isRoot());
        var initializers = Stream.of(registrations, subs, buildTokens)
                .flatMap(Function.identity())
                .collect(Code.joining("\n"));
        return Code.concat(
                resolveHeader("Callbacks for"),
                Code.format(
                        """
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
                        """,
                        callbacksClass(),
                        PresetCallbacks.class,
                        builderClass(),
                        recordName,
                        Consumer.class,
                        Callbacks.class,
                        PresetCallbacksInitializer.class,
                        utils.typeRef(jsonRecord),
                        initializers));
    }

    private Code header(String description, Provenance provenance) {
        var generatedBy = "Generated at " + provenance.timestamp() + " by " + provenance.user();
        return Code.format(
                """
                /// %1$s [%2$s]
                ///
                /// %3$s
                @%4$s(
                    value = %5$s,
                    date = %6$s,
                    comments = %7$s
                )
                """,
                description,
                recordName,
                generatedBy,
                Generated.class,
                quoted(JsonRecordProcessor.class.getCanonicalName()),
                quoted(provenance.timestamp()),
                quoted(description + " " + recordName));
    }

    private Code simpleHeader(String description) {
        return Code.format(
                """
                /// %1$s [%2$s]
                @%3$s(
                    value = %4$s,
                    comments = %5$s
                )
                """,
                description,
                recordName,
                Generated.class,
                quoted(JsonRecordProcessor.class.getCanonicalName()),
                quoted(description + " " + recordName));
    }

    private Code callbackRegistration(RecordAttribute attribute) {
        var jsonName = quoted(attribute.jsonName());
        return switch (attribute.kind()) {
            case VALUE ->
                Code.format(
                        "on%s(%s, %s::%s)", attribute.callbackEvent(), jsonName, builderClass(), attribute.mutator());
            case ENUM ->
                Code.format(
                        "onEnum(%s, %s::valueOf, %s::%s)",
                        jsonName, utils.render(attribute.componentType()), builderClass(), attribute.mutator());
            case RECORD ->
                Code.format(
                        "onObject(%s, (callbacks, builder) -> %s.create(callbacks, builder::%s))",
                        jsonName,
                        generatedClass(attribute.componentType(), GenTarget.CALLBACKS.suffix),
                        attribute.mutator());
            case MAP ->
                Code.format(
                        "onObject(%s, (callbacks, builder) -> %s.create(callbacks, builder::%s))",
                        jsonName, MapCallbacks.class, attribute.mutator());
        };
    }

    private Code writeCall(RecordAttribute attribute) {
        var writer = switch (attribute.kind()) {
            case MAP -> Code.format(", new %s()", MapWriter.class);
            case RECORD ->
                Code.format(", new %s()", generatedClass(attribute.componentType(), GenTarget.WRITER.suffix));
            case VALUE, ENUM -> Code.text(attribute.requiresConversion() ? ", this::value" : "");
        };
        return Code.format(
                "%s(%s, object.%s()%s)",
                attribute.fieldEvent(), quoted(attribute.jsonName()), attribute.javaName(), writer);
    }

    private Code builderMembers(RecordAttribute attribute) {
        return switch (attribute.cardinality()) {
            case SINGLE ->
                Code.format("""

                        private %1$s %2$s;

                        void %3$s(%1$s %2$s) {
                            this.%2$s = %2$s;
                        }
                    """, utils.render(attribute.element().asType()), attribute.javaName(), attribute.setter());
            case LIST, ARRAY ->
                Code.format(
                        """

                            private %1$s<%2$s> %3$s;

                            void %4$s(%5$s %6$s) {
                                if (this.%3$s == null) {
                                    this.%3$s = new %7$s<>();
                                }
                                this.%3$s.add(%6$s);
                            }
                        """,
                        List.class,
                        utils.boxedName(attribute.componentType()),
                        attribute.javaName(),
                        attribute.adder(),
                        utils.render(attribute.componentType()),
                        attribute.singularName(),
                        ArrayList.class);
        };
    }

    private Code converter(TypeKind primitiveKind) {
        return Code.format(
                """

                    private static %1$s[] %2$s(%3$s<%4$s> list) {
                        var result = new %1$s[list.size()];
                        var i = 0;
                        for (%4$s value : list) {
                            result[i++] = value;
                        }
                        return result;
                    }
                """,
                primitiveName(primitiveKind), converterName(primitiveKind), List.class, utils.boxedName(primitiveKind));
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

    /// Resolve the type references in the code, and write the source with package declaration and imports.
    ///
    /// @param className Simple name of the class that the code declares
    /// @param code      Code
    /// @return Path of generated file
    private Path write(String className, Code code) {
        var name = qualified(jsonRecordPackage, className);
        var imports = Imports.resolve(
                packageName(), reservedNames(className), code.refs().toList());
        var packageDeclaration = jsonRecordPackage.isUnnamed() ? "" : "package " + packageName() + ";\n\n";
        var importDeclarations = imports.lines().isEmpty() ? "" : String.join("\n", imports.lines()) + "\n\n";
        var source = Code.concat(Code.text(packageDeclaration), Code.text(importDeclarations), code);
        var file = fileForName.apply(name);
        try (var writer = file.openWriter()) {
            writer.write((decorate ? source.decorated(Decoration.of(className)) : source).expand(imports::name));
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write " + name, e);
        }
        return Path.of(file.getName());
    }

    private String packageName() {
        return jsonRecordPackage.isUnnamed()
                ? ""
                : jsonRecordPackage.getQualifiedName().toString();
    }

    /// @param className Simple name of the class that a source file declares
    /// @return Simple names that an import must not hide: the class, and the types in the package
    private Set<String> reservedNames(String className) {
        return Stream.concat(
                        Stream.of(className),
                        jsonRecordPackage.getEnclosedElements().stream()
                                .map(element -> element.getSimpleName().toString()))
                .collect(Collectors.toUnmodifiableSet());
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
        return targetClass(GenTarget.WRITER);
    }

    private String builderClass() {
        return targetClass(GenTarget.BUILDER);
    }

    private String callbacksClass() {
        return targetClass(GenTarget.CALLBACKS);
    }

    private String targetClass(GenTarget target) {
        return flatName(jsonRecord) + target.suffix;
    }

    /// @param recordType Another record type
    /// @param suffix Suffix of the generated class
    /// @return Reference to a class generated for the other record type
    private TypeRef generatedClass(TypeMirror recordType, String suffix) {
        var typeElement = utils.typeElement(recordType);
        return TypeRef.of(utils.packageOf(typeElement), List.of(flatName(typeElement) + suffix));
    }

    private Code constructorArgument(RecordAttribute attribute) {
        var name = attribute.javaName();
        if (attribute.cardinality() != RecordAttribute.Cardinality.ARRAY) {
            return Code.text(name);
        }
        var conversion = attribute.isPrimitiveArray()
                ? Code.format("%s(%s)", converterName(attribute.componentType().getKind()), name)
                : Code.format("%s.toArray(%s[]::new)", name, utils.render(attribute.componentType()));
        return Code.format("%s == null ? null : %s", name, conversion);
    }

    private static final String DEFAULT_FACTORY_SUFFIX = "RW";

    /// @return What a component is, if it is not a single value
    private static String description(RecordAttribute attribute) {
        return switch (attribute.cardinality()) {
            case LIST -> "a list";
            case ARRAY -> "an array";
            case SINGLE -> attribute.kind() == RecordAttribute.Kind.MAP ? "a map" : "a record";
        };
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

    enum GenTarget {
        RW("RW"),
        WRITER("_Writer"),
        BUILDER("_Builder"),
        CALLBACKS("_Callbacks");
        private final String suffix;

        GenTarget(String suffix) {
            this.suffix = suffix;
        }
    }
}
