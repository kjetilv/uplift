package com.github.kjetilv.uplift.json.gen;

import module java.base;
import module java.compiler;

import javax.lang.model.type.TypeVariable;
import javax.lang.model.type.WildcardType;

/// Renders types as [Code]. Type annotations are dropped, and declared types become type references.
final class SourceTypes extends SimpleTypeVisitor14<Code, Void> {
    private final Function<TypeElement, TypeRef> typeRefs;

    /// @param typeRefs Reference for a declared type
    SourceTypes(Function<TypeElement, TypeRef> typeRefs) {
        this.typeRefs = Objects.requireNonNull(typeRefs, "typeRefs");
    }

    Code render(TypeMirror type) {
        return type.accept(this, null);
    }

    @Override
    protected Code defaultAction(TypeMirror type, Void unused) {
        throw new IllegalArgumentException("Cannot render type of kind " + type.getKind() + ": " + type);
    }

    @Override
    public Code visitPrimitive(PrimitiveType type, Void unused) {
        return Code.text(type.getKind().name().toLowerCase(Locale.ROOT));
    }

    @Override
    public Code visitArray(ArrayType type, Void unused) {
        return Code.format("%s[]", render(type.getComponentType()));
    }

    @Override
    public Code visitDeclared(DeclaredType type, Void unused) {
        var name = Code.ref(typeRefs.apply((TypeElement) type.asElement()));
        var arguments = type.getTypeArguments();
        return arguments.isEmpty()
                ? name
                : Code.format(
                        "%s<%s>", name, arguments.stream().map(this::render).collect(Code.joining(", ")));
    }

    @Override
    public Code visitTypeVariable(TypeVariable type, Void unused) {
        return Code.text(type.asElement().getSimpleName().toString());
    }

    @Override
    public Code visitWildcard(WildcardType type, Void unused) {
        return Optional.ofNullable(type.getExtendsBound())
                .map(bound -> Code.format("? extends %s", render(bound)))
                .or(() -> Optional.ofNullable(type.getSuperBound())
                        .map(bound -> Code.format("? super %s", render(bound))))
                .orElseGet(() -> Code.text("?"));
    }
}
