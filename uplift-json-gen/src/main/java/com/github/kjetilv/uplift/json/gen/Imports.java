package com.github.kjetilv.uplift.json.gen;

import module java.base;

/// Names for the types that one generated source file refers to, and the imports for them.
///
/// The rules use the simple name of the outermost type, which is the name that an import makes visible:
///
/// 1. A type in the package of the file uses its name relative to the package, and needs no import.
/// 2. A type from another package uses its qualified name if its simple name is reserved, or if a type from a
///    third package has the same simple name. Reserved names are the names of types in the package of the file,
///    including the class that the file declares.
/// 3. A type from `java.lang`, or from the unnamed package, needs no import.
/// 4. Another type gets an import.
///
/// @param names Name in the source, for each type
/// @param lines Import declarations, sorted, one per line
record Imports(Map<TypeRef, String> names, List<String> lines) {
    Imports {
        names = Map.copyOf(names);
        lines = List.copyOf(lines);
    }

    /// @param packageName Package of the generated file, empty for the unnamed package
    /// @param reservedNames Simple names of types in the package, and of the class that the file declares
    /// @param refs Types that the file refers to
    /// @return Names and imports
    static Imports resolve(String packageName, Set<String> reservedNames, Collection<TypeRef> refs) {
        var distinctRefs = Set.copyOf(refs);
        var localNames = distinctRefs.stream()
                .filter(ref -> ref.packageName().equals(packageName))
                .map(TypeRef::outerName);
        var reserved = Stream.concat(reservedNames.stream(), localNames).collect(Collectors.toUnmodifiableSet());
        var foreign = distinctRefs.stream()
                .filter(ref -> !ref.packageName().equals(packageName))
                .toList();
        var ambiguous = foreign.stream()
                .collect(Collectors.groupingBy(
                        TypeRef::outerName, Collectors.mapping(TypeRef::importName, Collectors.toSet())))
                .entrySet()
                .stream()
                .filter(entry -> entry.getValue().size() > 1 || reserved.contains(entry.getKey()))
                .map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());
        var names = distinctRefs.stream()
                .collect(Collectors.toUnmodifiableMap(
                        Function.identity(),
                        ref -> foreign.contains(ref) && ambiguous.contains(ref.outerName())
                                ? ref.qualifiedName()
                                : ref.shortName()));
        var lines = foreign.stream()
                .filter(ref -> !ambiguous.contains(ref.outerName()))
                .filter(ref ->
                        !ref.packageName().isEmpty() && !ref.packageName().equals(JAVA_LANG))
                .map(ref -> "import " + ref.importName() + ";")
                .distinct()
                .sorted()
                .toList();
        return new Imports(names, lines);
    }

    /// @param ref A type that the file refers to
    /// @return Name of the type in the source
    String name(TypeRef ref) {
        return Optional.ofNullable(names.get(ref))
                .orElseThrow(() -> new IllegalArgumentException("Unknown type " + ref.qualifiedName()));
    }

    private static final String JAVA_LANG = "java.lang";
}
