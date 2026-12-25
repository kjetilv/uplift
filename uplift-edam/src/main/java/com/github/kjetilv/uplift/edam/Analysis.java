package com.github.kjetilv.uplift.edam;

import static com.github.kjetilv.uplift.edam.internal.Utils.Lists.requireNotEmpty;
import static java.util.Objects.requireNonNull;

import module java.base;

import com.github.kjetilv.uplift.edam.patterns.Occurrence;
import com.github.kjetilv.uplift.edam.patterns.PatternMatch;
import com.github.kjetilv.uplift.edam.patterns.PatternOccurrence;
import com.github.kjetilv.uplift.edam.patterns.Timelined;
import com.github.kjetilv.uplift.edam.patterns.Timespan;
import com.github.kjetilv.uplift.hash.Hash;
import com.github.kjetilv.uplift.hash.HashKind;

/// Analysis of repeated occurrences.  Spans
@SuppressWarnings("unused")
public sealed interface Analysis<H extends HashKind<H>> extends Timelined {
    ZoneId UTC = ZoneId.of("UTC");

    /// @return The number of occurrences of the [#trigger()] id
    default int triggerHashCount() {
        return count(trigger().hash());
    }

    /// @return The number of occurrences in all patterns in total
    default int hashesCount() {
        return count(null);
    }

    default Hash<H> triggerHash() {
        return trigger().hash();
    }

    /// @return UTC time in milliseconds resolution
    default ZonedDateTime utcTime() {
        return startTime().truncatedTo(java.time.temporal.ChronoUnit.MILLIS).atZone(UTC);
    }

    /// @return The time of the [trigger][#trigger()].
    @Override
    default Instant startTime() {
        return firstOccurrence().time();
    }

    /// @return The duration of the analysis, as in the duration between
    /// [first occurrence][#firstOccurrence()] and the [trigger][#trigger()].
    @Override
    default Duration duration() {
        return Duration.between(firstOccurrence().time(), trigger().time());
    }

    default Stream<PatternMatch<H>> combinedMatches() {
        return Stream.empty();
    }

    default Instant lastTime() {
        return trigger().time();
    }

    /// @return The number of distinct occurrences in all [#distinctPatternsCount()] total
    int distinctOccurrencesCount();

    /// @return The earliest occurrence in the analysis
    Occurrence<H> firstOccurrence();

    /// @return The occurrence that triggered the analysis, ie. the latest occurrence
    Occurrence<H> trigger();

    /// @return The number of patterns detected in this analysis
    int distinctPatternsCount();

    /// @return The number of occurences of the Id
    int count(Hash<H> hash);

    String toPatternMatchesString();

    /// @return The simple component of this analysis, if any.
    Optional<Repeats<H>> simpleMatch();

    private static <H extends HashKind<H>> String toShortHashString(List<Hash<H>> hashes) {
        return hashes.stream().map(Hash::toShortString).collect(Collectors.joining("—"));
    }

    /// No repeats of the item in the given timespan/history length.
    ///
    /// @param trigger Occurrence
    record Single<H extends HashKind<H>>(Occurrence<H> trigger) implements Analysis<H> {
        @Override
        public Timespan timespan() {
            return new Timespan(startTime());
        }

        @Override
        public Duration duration() {
            return Duration.ZERO;
        }

        @Override
        public int distinctOccurrencesCount() {
            return 1;
        }

        @Override
        public Occurrence<H> firstOccurrence() {
            return trigger;
        }

        @Override
        public int distinctPatternsCount() {
            return 0;
        }

        @Override
        public int count(Hash<H> hash) {
            return 1;
        }

        @Override
        public String toPatternMatchesString() {
            return trigger.hash().toShortString();
        }

        @Override
        public Optional<Repeats<H>> simpleMatch() {
            return Optional.empty();
        }

        @Override
        public String toString() {
            return getClass().getSimpleName() + "[" + trigger + "]";
        }
    }

    /// Simple repeats of a single item, in the given timespan/history length.
    ///
    /// @param occurrences The occurrences
    record Repeats<H extends HashKind<H>>(List<Occurrence<H>> occurrences) implements Analysis<H> {
        @Override
        public Duration duration() {
            return Duration.between(startTime(), lastTime());
        }

        @Override
        public int distinctOccurrencesCount() {
            return 1;
        }

        @Override
        public Occurrence<H> firstOccurrence() {
            return occurrences.getFirst();
        }

        @Override
        public Occurrence<H> trigger() {
            return occurrences.getLast();
        }

        @Override
        public int distinctPatternsCount() {
            return 1;
        }

        @Override
        public int count(Hash<H> hash) {
            return Math.toIntExact(occurrences.stream()
                    .filter(occ -> hash == null || hash.equals(occ.hash()))
                    .count());
        }

        @Override
        public String toPatternMatchesString() {
            return toShortHashString(occurrences.stream().map(Occurrence::hash).toList());
        }

        @Override
        public Optional<Repeats<H>> simpleMatch() {
            return Optional.of(this);
        }

        @Override
        public Timespan timespan() {
            return new Timespan(startTime(), lastTime());
        }
    }

    /// Various repeated sequences involving the item, in the given timespan/history length.  Can be
    /// [projected][#simple()] onto a [simple][Repeats] analysis.
    ///
    /// @param trigger Trigger for the analysis
    /// @param matches The matches
    record Patterns<H extends HashKind<H>>(Occurrence<H> trigger, List<PatternMatch<H>> matches)
            implements Analysis<H> {
        public Patterns {
            requireNonNull(trigger, "occurrence");
            requireNotEmpty(matches, "sequences");
            if (matches.stream().filter(PatternMatch::isSimple).count() != 1) {
                throw new IllegalArgumentException("Execpted exactly one simple match, got: " + matches);
            }
        }

        @Override
        public Duration duration() {
            return Duration.between(startTime(), lastTime());
        }

        @Override
        public Stream<PatternMatch<H>> combinedMatches() {
            return matches.stream().filter(PatternMatch::isCombined);
        }

        @Override
        public int distinctOccurrencesCount() {
            return Math.toIntExact(matches.stream()
                    .map(PatternMatch::occurrences)
                    .flatMap(Collection::stream)
                    .map(PatternOccurrence::occurrences)
                    .flatMap(Collection::stream)
                    .map(Occurrence::hash)
                    .distinct()
                    .count());
        }

        public Occurrence<H> firstOccurrence() {
            return matches.stream()
                    .min(Comparator.comparing(PatternMatch::startTime))
                    .map(PatternMatch::firstOccurrence)
                    .orElseThrow();
        }

        @Override
        public int distinctPatternsCount() {
            return matches.size();
        }

        @Override
        public int count(Hash<H> hash) {
            var occurrences = matches.stream()
                    .flatMap(patternMatch -> patternMatch.occurrences().stream()
                            .flatMap(patternOccurrence -> patternOccurrence.occurrences().stream()
                                    .filter(occurrence -> hash == null || hash.equals(occurrence.hash()))));
            return Math.toIntExact(occurrences.distinct().count());
        }

        @Override
        public String toPatternMatchesString() {
            return PatternMatch.toShortString(matches);
        }

        @Override
        public Optional<Repeats<H>> simpleMatch() {
            return matches.stream()
                    .filter(PatternMatch::isSimple)
                    .findFirst()
                    .flatMap(PatternMatch::singleOccurrence)
                    .map(Repeats::new);
        }

        @Override
        public Timespan timespan() {
            return new Timespan(startTime(), lastTime());
        }

        @SafeVarargs
        public final List<PatternOccurrence<H>> occurrences(Hash<H>... hashes) {
            return occurrences(List.of(hashes));
        }

        /// Project this analysis onto a simple analysis, showing only the number of
        /// times the [triggers][#trigger()] has occurred
        ///
        /// @return Simple analysis
        public Repeats<H> simple() {
            var simplePattern = matches().stream()
                    .filter(PatternMatch::isSimple)
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("No simple occurrence found: " + this));
            var occurrences = simplePattern.occurrences().stream()
                    .map(PatternOccurrence::occurrences)
                    .flatMap(Collection::stream)
                    .toList();
            return new Repeats<>(occurrences);
        }

        public List<PatternOccurrence<H>> occurrences(List<Hash<H>> hashes) {
            return matches.stream()
                    .filter(patternOccurrences1 ->
                            patternOccurrences1.hashPattern().hashes().equals(hashes))
                    .map(PatternMatch::occurrences)
                    .flatMap(List::stream)
                    .toList();
        }

        @Override
        public String toString() {
            return getClass().getSimpleName() + "[" + trigger + ": /"
                    + matches.size() + "<"
                    + matches.stream().map(PatternMatch::toString).collect(Collectors.joining(",")) + ">]";
        }
    }
}
