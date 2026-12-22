package com.github.kjetilv.uplift.json.gen;

import module java.base;

/// Generated source code, with references to types. When the code is expanded, each reference becomes a simple
/// name or a qualified name, see [Imports].
///
/// @param parts Text and type references, in order
/// @param decoration If not null, the expanded text is laid over this canvas. Code that is part of other code is not
///     decorated, only the code that is expanded
record Code(List<Part> parts, Decoration decoration) {
    static final Code EMPTY = new Code(List.of());

    Code {
        parts = List.copyOf(Objects.requireNonNull(parts, "parts"));
    }

    Code(List<Part> parts) {
        this(parts, null);
    }

    static Code text(String text) {
        return text.isEmpty() ? EMPTY : new Code(List.of(new Text(text)));
    }

    static Code ref(TypeRef type) {
        return new Code(List.of(new Ref(type)));
    }

    /// @param value [Code], [TypeRef], [Class], or another object, which becomes text
    /// @return Code for the value
    static Code of(Object value) {
        return switch (value) {
            case Code code -> code;
            case TypeRef type -> ref(type);
            case Class<?> type -> ref(TypeRef.of(type));
            case null -> throw new NullPointerException("value");
            default -> text(String.valueOf(value));
        };
    }

    /// Format code, like [String#formatted]. The template can use `%s`, `%N$s` and `%%`.
    ///
    /// @param template Template
    /// @param arguments Arguments, see [#of(Object)]
    /// @return Formatted code
    static Code format(String template, Object... arguments) {
        var matches = FORMAT.matcher(template).results().toList();
        var formatted = IntStream.range(0, matches.size()).mapToObj(i -> {
            var match = matches.get(i);
            var before = text(template.substring(i == 0 ? 0 : matches.get(i - 1).end(), match.start()));
            return concat(before, argument(match, matches.subList(0, i), arguments));
        });
        var after = text(
                template.substring(matches.isEmpty() ? 0 : matches.getLast().end()));
        return concat(Stream.concat(formatted, Stream.of(after)));
    }

    static Code concat(Code... codes) {
        return concat(Arrays.stream(codes));
    }

    static Code concat(Stream<Code> codes) {
        return new Code(codes.flatMap(code -> code.parts().stream()).toList());
    }

    /// @param separator Text between each element
    /// @return Collector that joins code, like [Collectors#joining(CharSequence)]
    static Collector<Code, ?, Code> joining(String separator) {
        return Collectors.collectingAndThen(
                Collectors.toList(),
                codes -> concat(IntStream.range(0, codes.size())
                        .mapToObj(i -> i == 0 ? codes.getFirst() : concat(text(separator), codes.get(i)))));
    }

    /// @param decoration Decoration
    /// @return The same code, decorated when expanded
    Code decorated(Decoration decoration) {
        return new Code(parts, Objects.requireNonNull(decoration, "decoration"));
    }

    /// @return True if the expanded text is decorated
    boolean decorate() {
        return decoration != null;
    }

    /// @return All type references, in order, with duplicates
    Stream<TypeRef> refs() {
        return parts.stream().flatMap(part -> part instanceof Ref(var type) ? Stream.of(type) : Stream.empty());
    }

    /// @param names Name of each type reference
    /// @return Source text, decorated if [#decorate()]
    String expand(Function<TypeRef, String> names) {
        var text = parts.stream()
                .map(part -> switch (part) {
                    case Text(var partText) -> partText;
                    case Ref(var type) -> names.apply(type);
                })
                .collect(Collectors.joining());
        return decorate() ? decoration.overlay(text) : text;
    }

    sealed interface Part permits Text, Ref {}

    record Text(String text) implements Part {
        Text {
            Objects.requireNonNull(text, "text");
        }
    }

    record Ref(TypeRef type) implements Part {
        Ref {
            Objects.requireNonNull(type, "type");
        }
    }

    private static final Pattern FORMAT = Pattern.compile("%(?:(\\d+)\\$)?s|%%");

    /// @param match Format specifier
    /// @param previous Format specifiers before this one
    /// @param arguments Arguments
    /// @return Code for the specifier
    private static Code argument(MatchResult match, List<MatchResult> previous, Object... arguments) {
        if (match.group().equals("%%")) {
            return text("%");
        }
        var index = match.group(1) == null
                ? (int) previous.stream()
                        .filter(result ->
                                result.group(1) == null && !result.group().equals("%%"))
                        .count()
                : Integer.parseInt(match.group(1)) - 1;
        if (index < 0 || index >= arguments.length) {
            throw new IllegalArgumentException(
                    "No argument for " + match.group() + ", " + arguments.length + " arguments");
        }
        return of(arguments[index]);
    }

    /// @return Source text, with qualified names
    @Override
    public String toString() {
        return expand(TypeRef::qualifiedName);
    }
}
