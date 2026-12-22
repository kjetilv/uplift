package com.github.kjetilv.uplift.jmh;

import module java.base;

import com.github.kjetilv.uplift.json.records.RecordReader;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;

/// Reads the UN General Assembly voting records in `unga.csv` with three record types, to compare the strategies:
///
/// - [VotingRecord]: nested records, with typed values: an enum, a [LocalDate], a [URI] and integers
/// - [FlatVotingRecord]: the same typed values, with no nested records
/// - [FlatStringVotingRecord]: no nested records, and every value a string
///
/// All three read the same bytes from an array. [#setup()] checks that the three give the same values.
@State(Scope.Benchmark)
@Fork(2)
@Warmup(iterations = 3, time = 2)
@Measurement(iterations = 5, time = 2)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
public class CsvVotingBenchmark {

    private byte[] bytes;

    @Setup
    public void setup() {
        bytes = BenchmarkData.bytes("unga.csv");
        var nested = read(VotingRecordRW.INSTANCE.csvBytesReader());
        var flat = read(FlatVotingRecordRW.INSTANCE.csvBytesReader());
        var strings = read(FlatStringVotingRecordRW.INSTANCE.csvBytesReader());
        if (nested.isEmpty() || nested.size() != flat.size() || flat.size() != strings.size()) {
            throw new IllegalStateException(
                    "Row counts differ: " + nested.size() + ", " + flat.size() + ", " + strings.size());
        }
        for (var i = 0; i < flat.size(); i++) {
            var expected = flat.get(i);
            if (!expected.equals(flat(nested.get(i)))) {
                throw new IllegalStateException("Nested row " + i + " differs: " + nested.get(i) + " <> " + expected);
            }
            if (!strings(expected).equals(strings.get(i))) {
                throw new IllegalStateException("String row " + i + " differs: " + strings.get(i) + " <> " + expected);
            }
        }
    }

    @Benchmark
    public void nested(Blackhole blackhole) {
        VotingRecordRW.INSTANCE.csvBytesReader().read(bytes, blackhole::consume);
    }

    @Benchmark
    public void flat(Blackhole blackhole) {
        FlatVotingRecordRW.INSTANCE.csvBytesReader().read(bytes, blackhole::consume);
    }

    @Benchmark
    public void flatStrings(Blackhole blackhole) {
        FlatStringVotingRecordRW.INSTANCE.csvBytesReader().read(bytes, blackhole::consume);
    }

    private <R extends Record> List<R> read(RecordReader<byte[], R> reader) {
        var rows = new ArrayList<R>();
        reader.read(bytes, rows::add);
        return rows;
    }

    private static FlatVotingRecord flat(VotingRecord row) {
        var item = row.item();
        var country = row.country();
        var counts = row.counts();
        return new FlatVotingRecord(
                row.id(),
                item == null ? null : item.session(),
                item == null ? null : item.resolution(),
                item == null ? null : item.draft(),
                item == null ? null : item.report(),
                item == null ? null : item.meeting(),
                item == null ? null : item.title(),
                item == null ? null : item.agendaTitle(),
                item == null ? null : item.subjects(),
                item == null ? null : item.note(),
                item == null ? null : item.link(),
                country == null ? null : country.name(),
                country == null ? null : country.code(),
                row.vote() == null
                        ? null
                        : FlatVotingRecord.Vote.valueOf(row.vote().name()),
                row.date(),
                counts == null ? null : counts.totalYes(),
                counts == null ? null : counts.totalNo(),
                counts == null ? null : counts.totalAbstentions(),
                counts == null ? null : counts.totalNonVoting(),
                counts == null ? null : counts.totalCountries());
    }

    private static FlatStringVotingRecord strings(FlatVotingRecord row) {
        return new FlatStringVotingRecord(
                row.id(),
                row.session(),
                row.resolution(),
                row.draft(),
                row.report(),
                row.meeting(),
                row.title(),
                row.agendaTitle(),
                row.subjects(),
                row.note(),
                string(row.link()),
                row.name(),
                row.code(),
                string(row.vote()),
                string(row.date()),
                string(row.totalYes()),
                string(row.totalNo()),
                string(row.totalAbstentions()),
                string(row.totalNonVoting()),
                string(row.totalCountries()));
    }

    private static String string(Object value) {
        return value == null ? null : value.toString();
    }
}
