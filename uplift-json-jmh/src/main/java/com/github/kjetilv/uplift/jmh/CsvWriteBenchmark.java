package com.github.kjetilv.uplift.jmh;

import module java.base;

import org.apache.commons.csv.CSVFormat;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import tools.jackson.databind.ObjectWriter;
import tools.jackson.dataformat.csv.CsvMapper;
import tools.jackson.dataformat.csv.CsvSchema;

/// Writes [Trade] records as CSV with a header row, with generated uplift writers, Jackson CSV and Apache Commons
/// CSV.
///
/// The records are the data of [CsvReadBenchmark], read once with uplift during setup. All libraries write the same
/// instances. One operation writes all [#rows] records.
///
/// * `*String`: Writes to a [String]
/// * `*Stream`: Writes UTF-8 to a [ByteArrayOutputStream], which is reset and reused for each operation
/// * `upliftChannel`: Writes UTF-8 to the same stream, through a channel. Only uplift has a channel writer
///
/// Commons CSV has no binding to records. [#commonsCsv(Appendable)] gives it the values of each record by
/// position.
@State(Scope.Benchmark)
@Fork(1)
@Warmup(iterations = 3, time = 2)
@Measurement(iterations = 5, time = 2)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
public class CsvWriteBenchmark {
    @Param({"10000"})
    public int rows;
    /// Average number of words in a description, see [CsvReadBenchmark#words]
    @Param({"5", "50"})
    public int words;

    private List<Trade> trades;
    private ObjectWriter jacksonWriter;
    private CSVFormat commonsCsvFormat;
    private ByteArrayOutputStream out;
    private WritableByteChannel channel;

    @Setup
    public void setup() {
        var csv = CsvReadBenchmark.csv(rows, words);
        var list = new ArrayList<Trade>();
        TradeRW.INSTANCE.csvReader().read(csv, list::add);
        this.trades = List.copyOf(list);
        this.jacksonWriter = CsvMapper.builder()
                .build()
                .writer(CsvSchema.builder()
                        .addColumns(List.of(COLUMNS), CsvSchema.ColumnType.STRING)
                        .setUseHeader(true)
                        .build());
        this.commonsCsvFormat = CSVFormat.DEFAULT
                .builder()
                .setHeader(COLUMNS)
                .setRecordSeparator('\n')
                .get();
        this.out = new ByteArrayOutputStream(csv.length() * 2);
        this.channel = Channels.newChannel(out);
        verify();
    }

    @Benchmark
    public String upliftString() {
        return TradeRW.INSTANCE.csvString(trades);
    }

    @Benchmark
    public String jacksonString() {
        return jacksonWriter.writeValueAsString(trades);
    }

    @Benchmark
    public String commonsCsvString() {
        var builder = new StringBuilder();
        commonsCsv(builder);
        return builder.toString();
    }

    @Benchmark
    public int upliftStream() {
        out.reset();
        try (var writer = TradeRW.INSTANCE.csvWriter(out)) {
            writer.write(trades);
        }
        return out.size();
    }

    @Benchmark
    public int upliftChannel() {
        out.reset();
        try (var writer = TradeRW.INSTANCE.csvWriter(channel)) {
            writer.write(trades);
        }
        return out.size();
    }

    @Benchmark
    public int jacksonStream() {
        out.reset();
        try (var writer = jacksonWriter.writeValues(out)) {
            writer.writeAll(trades);
        }
        return out.size();
    }

    @Benchmark
    public int commonsCsvStream() {
        out.reset();
        try (var writer = new OutputStreamWriter(out, StandardCharsets.UTF_8)) {
            commonsCsv(writer);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.size();
    }

    private void commonsCsv(Appendable appendable) {
        try (var printer = commonsCsvFormat.print(appendable)) {
            for (var trade : trades) {
                printer.printRecord(
                        trade.id(),
                        trade.symbol(),
                        trade.description(),
                        trade.quantity(),
                        trade.price(),
                        trade.settled());
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /// Fails the trial if an output does not read back as the same records. The text can differ from the input,
    /// since a price such as `12.30` is written as `12.3`.
    private void verify() {
        if (trades.size() != rows) {
            throw new IllegalStateException("Expected " + rows + " rows, uplift read " + trades.size());
        }
        Map.<String, Supplier<String>>of(
                        "uplift string",
                        this::upliftString,
                        "jackson string",
                        this::jacksonString,
                        "commons csv string",
                        this::commonsCsvString,
                        "uplift stream",
                        () -> stream(this::upliftStream),
                        "uplift channel",
                        () -> stream(this::upliftChannel),
                        "jackson stream",
                        () -> stream(this::jacksonStream),
                        "commons csv stream",
                        () -> stream(this::commonsCsvStream))
                .forEach((name, write) -> {
                    var read = new ArrayList<Trade>();
                    TradeRW.INSTANCE.csvReader().read(write.get(), read::add);
                    if (!trades.equals(read)) {
                        throw new IllegalStateException(name + " wrote other records than the input");
                    }
                });
    }

    private String stream(IntSupplier write) {
        write.getAsInt();
        return out.toString(StandardCharsets.UTF_8);
    }

    private static final String[] COLUMNS = {"id", "symbol", "description", "quantity", "price", "settled"};
}
