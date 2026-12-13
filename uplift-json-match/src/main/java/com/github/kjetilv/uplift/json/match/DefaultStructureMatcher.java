package com.github.kjetilv.uplift.json.match;

import module java.base;

import com.github.kjetilv.uplift.json.match.Path.Destination;
import com.github.kjetilv.uplift.json.match.Path.ExactMatches;
import com.github.kjetilv.uplift.json.match.Path.ExactObject;
import com.github.kjetilv.uplift.json.match.Path.ObjectField;
import com.github.kjetilv.uplift.json.match.Path.Subsequence;
import com.github.kjetilv.uplift.json.match.Path.Subset;

record DefaultStructureMatcher<T>(T main, Structure<T> str, Structures.ArrayStrategy arr)
        implements StructureMatcher<T>, StructureExtractor<T>, StructureDiffer<T> {

    DefaultStructureMatcher {
        Objects.requireNonNull(main, "main");
        Objects.requireNonNull(str, "str");
    }

    @Override
    public Match<T> match(T part) {
        return new PathsMatch<>(pathsIn(part).flatMap(path -> path.probe(main)).toList());
    }

    @Override
    public Optional<T> extract(T mask) {
        return pathsIn(mask)
                .flatMap(path -> path.extract(main))
                .map(Extract::value)
                .reduce(str::combine);
    }

    @Override
    public Map<Pointer<T>, Diff<T>> subdiff(T subset) {
        var entries = pointersIn(subset)
                .sorted(Comparator.naturalOrder())
                .flatMap(pointer -> subdiff(pointer, subset))
                .map(entry -> Map.entry(entry.getKey(), entry.getValue()));
        return Maps.toMap(entries);
    }

    @SuppressWarnings("unchecked")
    @Override
    public Optional<T> diff(T subset) {
        return (Optional<T>) subdiff(subset).entrySet().stream()
                .map(entry -> entry.getKey().map(entry.getValue().found()))
                .reduce(Combine::objects)
                .map(Map.class::cast)
                .map(diff -> str.toObject(diff));
    }

    private Stream<Map.Entry<Pointer<T>, Diff<T>>> subdiff(Pointer<T> pointer, T subset) {
        return pointer.get(subset)
                .filter(value -> !str.isNull(value))
                .map(value -> pointer.get(main).findFirst().map(first -> new Diff<>(value, first)))
                .flatMap(Optional::stream)
                .filter(Diff::isDiff)
                .map(objectDiff -> Map.entry(pointer, objectDiff));
    }

    private Stream<Pointer<T>> pointersIn(T part) {
        if (str.isObject(part)) {
            if (str.namedFields(part).findAny().isEmpty()) {
                return empty();
            }
            return str.mapNamedFields(
                    part, (name, subpart) -> pointersIn(subpart).map(pointer -> Pointer.node(name, pointer, str)));
        }
        if (str.isArray(part)) {
            if (str.isEmpty(part)) {
                return empty();
            }
            var index = new AtomicInteger();
            Supplier<Integer> nextIndex = index::getAndIncrement;
            return str.mapArrayElements(
                    part, element -> pointersIn(element).map(pointer -> Pointer.array(nextIndex.get(), pointer, str)));
        }
        return empty();
    }

    private Stream<Path<T>> pathsIn(T part) {
        if (str.isObject(part)) {
            return Stream.of(new ExactObject<>(
                    str.mapNamedFields(
                                    part,
                                    (name, subpart) ->
                                            pathsIn(subpart).map(path -> new ObjectField<>(name, path, str)))
                            .toList(),
                    str));
        }
        if (str.isArray(part)) {
            return switch (arr) {
                case EXACT -> exact(arrayPaths(part));
                case SUBSET -> subset(arrayPaths(part));
                case null, default -> subseq(arrayPaths(part));
            };
        }
        return Stream.of(new Destination<>(part));
    }

    private Stream<Path<T>> arrayPaths(T part) {
        return str.mapArrayElements(part, this::pathsIn);
    }

    private Stream<Path<T>> exact(Stream<Path<T>> paths) {
        return Stream.of(new ExactMatches<>(paths.toList(), str));
    }

    private Stream<Path<T>> subseq(Stream<Path<T>> paths) {
        return Stream.of(new Subsequence<>(paths.toList(), str));
    }

    private Stream<Path<T>> subset(Stream<Path<T>> paths) {
        return paths.map(path -> new Subset<>(path, str));
    }

    private static final Pointer.Leaf<?> EMPTY_LEAF = Pointer.leaf();

    private static <T> Stream<Pointer<T>> empty() {
        return Stream.of(emptyLeaf());
    }

    @SuppressWarnings("unchecked")
    private static <T> Pointer.Leaf<T> emptyLeaf() {
        return (Pointer.Leaf<T>) EMPTY_LEAF;
    }
}
