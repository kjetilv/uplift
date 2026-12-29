package com.github.kjetilv.uplift.json.gen;

import module java.base;
import module java.compiler;

/// Reference to a type from generated code. A nested type is imported by its outermost type.
///
/// @param packageName Package of the type, empty for the unnamed package
/// @param nesting Simple names from the outermost type to the type, such as `[Eagle, Nest]`
record TypeRef(String packageName, List<String> nesting) {
    TypeRef {
        Objects.requireNonNull(packageName, "packageName");
        nesting = List.copyOf(Objects.requireNonNull(nesting, "nesting"));
        if (nesting.isEmpty()) {
            throw new IllegalArgumentException("No simple names for type in package `" + packageName + "`");
        }
    }

    /// @param type A class, not an array or primitive
    /// @return Reference to the class
    static TypeRef of(Class<?> type) {
        return new TypeRef(
                type.getPackageName(),
                Stream.<Class<?>>iterate(type, Objects::nonNull, Class::getDeclaringClass)
                        .map(Class::getSimpleName)
                        .toList()
                        .reversed());
    }

    /// @param packageElement Package of the type
    /// @param nesting Simple names from the outermost type to the type
    /// @return Reference to the type
    static TypeRef of(PackageElement packageElement, List<String> nesting) {
        return new TypeRef(
                packageElement.isUnnamed()
                        ? ""
                        : packageElement.getQualifiedName().toString(),
                nesting);
    }

    /// @return Simple name of the outermost type
    String outerName() {
        return nesting.getFirst();
    }

    /// @return Name relative to the package, such as `Eagle.Nest`
    String shortName() {
        return String.join(".", nesting);
    }

    String qualifiedName() {
        return qualify(shortName());
    }

    /// @return Qualified name of the outermost type
    String importName() {
        return qualify(outerName());
    }

    private String qualify(String name) {
        return packageName.isEmpty() ? name : packageName + "." + name;
    }
}
