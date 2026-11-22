package com.github.kjetilv.uplift.edam.internal;

import module java.base;
import com.github.kjetilv.uplift.edam.patterns.HashPattern;
import com.github.kjetilv.uplift.edam.patterns.Occurrence;
import com.github.kjetilv.uplift.edam.patterns.PatternMatch;
import com.github.kjetilv.uplift.edam.patterns.PatternOccurrence;
import com.github.kjetilv.uplift.hash.Hash;
import com.github.kjetilv.uplift.hash.HashKind;

record Progressions<H extends HashKind<H>>(
    Occurrence<H> current,
    Map<Hash<H>, List<HashPattern<H>>> starters,
    List<PatternOccurrence<H>> progressing,
    List<PatternOccurrence<H>> completed
) {
    static <H extends HashKind<H>> List<PatternMatch<H>> repeats(
        Occurrence<H> occurrence,
        List<HashPattern<H>> hashPatterns,
        Stream<Occurrence<H>> occurrences
    ) {
        return occurrences.reduce(
            new Progressions<>(occurrence, hashPatterns),
            Progressions::proceed,
            Utils.Lists.noCombine()
        ).resolve();
    }

    Progressions {
        Objects.requireNonNull(current, "current");
        Objects.requireNonNull(starters, "starters");
        Objects.requireNonNull(progressing, "progressing");
        Objects.requireNonNull(completed, "completed");
    }

    private Progressions(Occurrence<H> occurrence, List<HashPattern<H>> hashPatterns) {
        this(
            Objects.requireNonNull(occurrence, "occurrence"),
            group(Objects.requireNonNull(hashPatterns, "patterns")),
            Collections.emptyList(),
            Collections.emptyList()
        );
    }

    private Progressions<H> proceed(Occurrence<H> historical) {
        var historicalHash = historical.hash();
        var currentHash = current.hash();

        var stillViableProgressions =
            progressing.stream()
                .map(patternOccurrence ->
                    patternOccurrence.matchingOccurrence(historical))
                .flatMap(Optional::stream)
                .toList();

        Collection<HashPattern<H>> stillViableHashPatterns = stillViableProgressions.stream()
            .map(PatternOccurrence::hashPattern)
            .collect(Collectors.toSet());

        var newCandidates = starters.get(historicalHash)
            .stream()
            .filter(hashPattern ->
                hashPattern.isCandidate(historicalHash, currentHash) &&
                !stillViableHashPatterns.contains(hashPattern))
            .map(PatternOccurrence::new)
            .map(patternOccurrence ->
                patternOccurrence.matchingOccurrence(historical))
            .flatMap(Optional::stream)
            .toList();

        var progressCompleted = Stream.of(stillViableProgressions, newCandidates)
            .flatMap(Collection::stream)
            .filter(PatternOccurrence::match)
            .toList();

        var stillProgressing = Stream.of(stillViableProgressions, newCandidates)
            .flatMap(Collection::stream)
            .filter(((Predicate<PatternOccurrence<H>>) PatternOccurrence::match).negate())
            .toList();

        var completed = Stream.concat(
                completed().stream(),
                progressCompleted.stream()
            )
            .toList();

        return new Progressions<>(current, starters, stillProgressing, completed);
    }

    private List<PatternMatch<H>> resolve() {
        return completed.stream()
            .collect(Collectors.groupingBy(PatternOccurrence::hashPattern))
            .entrySet()
            .stream()
            .filter(entry ->
                entry.getValue().size() > 1)
            .map(Progressions::patternOccurrences)
            .peek(Progressions::checkMatch)
            .toList();
    }

    private static <H extends HashKind<H>> void checkMatch(PatternMatch<H> patternMatch) {
        if (!patternMatch.match()) {
            throw new IllegalStateException("Invariant failed, not a complete match: " + patternMatch);
        }
    }

    private static <H extends HashKind<H>> Map<Hash<H>, List<HashPattern<H>>> group(List<HashPattern<H>> hashPatterns) {
        return hashPatterns.stream()
            .collect(Collectors.groupingBy(pattern -> pattern.hashes().getFirst()));
    }

    private static <H extends HashKind<H>> PatternMatch<H> patternOccurrences(Map.Entry<HashPattern<H>, List<PatternOccurrence<H>>> entry) {
        return new PatternMatch<>(entry.getKey(), entry.getValue());
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + current.hash() + ":" +
               " progressing: " + progressing +
               " completed: " + completed +
               "]";
    }
}
