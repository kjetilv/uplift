package com.github.kjetilv.uplift.jmh;

import module java.base;

import com.github.kjetilv.uplift.json.records.RecordReader;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;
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
import org.openjdk.jmh.infra.Blackhole;
import tools.jackson.databind.ObjectReader;
import tools.jackson.dataformat.csv.CsvMapper;
import tools.jackson.dataformat.csv.CsvSchema;

/// Reads CSV with a header row into [Trade] records, with generated uplift readers, Jackson CSV and Apache Commons
/// CSV.
///
/// One operation reads the whole document, [#rows] rows. Each record goes to a [Blackhole].
///
/// The data is generated in [#setup()], with a fixed seed. One description in [#QUOTED_EVERY] contains a comma
/// and quotes, and is quoted. The others are not quoted.
///
/// A description has [#words] words on average, from `words - words / 2` to `words + words / 2`. Each word has
/// 3 to 6 letters. With 5 words, the data is the same as before this parameter was added.
///
/// The `upliftNested` benchmarks read the same data into [NestedTrade], which has two levels of nested records.
///
/// Commons CSV reads only from a [Reader], so it has no byte array input. It has no binding to records either. It
/// gives each row as a [CSVRecord] of strings, and [#trade(CSVRecord)] parses the typed cells and creates the record.
@SuppressWarnings("resource")
@State(Scope.Benchmark)
@Fork(1)
@Warmup(iterations = 3, time = 2)
@Measurement(iterations = 5, time = 2)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
public class CsvReadBenchmark {
    /// @param rows  Number of data rows
    /// @param words Average number of words in a description
    /// @return CSV with a header row and `\n` line ends
    static String csv(int rows, int words) {
        var random = new Random(42);
        return IntStream.range(0, rows)
                .mapToObj(i -> row(i, words, random))
                .collect(Collectors.joining("\n", "id,symbol,description,quantity,price,settled\n", "\n"));
    }

    @Param({"10000"})
    public int rows;
    /// Average number of words in a description
    @Param({"5", "50"})
    public int words;

    private RecordReader<byte[], Trade> bytesReader;
    private RecordReader<String, Trade> stringReader;
    private RecordReader<String, Trade> chunkedReader;
    private RecordReader<InputStream, Trade> streamReader;
    private RecordReader<byte[], NestedTrade> nestedBytesReader;
    private RecordReader<InputStream, NestedTrade> nestedStreamReader;
    private ObjectReader jacksonReader;
    private CSVFormat commonsCsvFormat;
    private byte[] bytes;
    private String string;

    @Setup
    public void setup() {
        this.bytesReader = TradeRW.INSTANCE.csvBytesReader();
        this.stringReader = TradeRW.INSTANCE.csvReader();
        this.chunkedReader = TradeRW.INSTANCE.csvChunkedReader();
        this.streamReader = TradeRW.INSTANCE.csvStreamReader();
        this.nestedBytesReader = NestedTradeRW.INSTANCE.csvBytesReader();
        this.nestedStreamReader = NestedTradeRW.INSTANCE.csvStreamReader();
        this.jacksonReader = CsvMapper.builder()
                .build()
                .readerFor(Trade.class)
                .with(CsvSchema.emptySchema().withHeader());
        this.commonsCsvFormat = CSVFormat.DEFAULT
                .builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .get();
        this.string = csv(rows, words);
        this.bytes = string.getBytes(StandardCharsets.UTF_8);
        verify();
    }

    @Benchmark
    public void upliftBytes(Blackhole blackhole) {
        bytesReader.read(bytes, blackhole::consume);
    }

    @Benchmark
    public void upliftNestedBytes(Blackhole blackhole) {
        nestedBytesReader.read(bytes, blackhole::consume);
    }

    @Benchmark
    public void upliftNestedStream(Blackhole blackhole) {
        nestedStreamReader.read(new ByteArrayInputStream(bytes), blackhole::consume);
    }

    @Benchmark
    public void jacksonBytes(Blackhole blackhole) {
        jacksonReader.<Trade>readValues(bytes).forEachRemaining(blackhole::consume);
    }

    @Benchmark
    public void upliftString(Blackhole blackhole) {
        stringReader.read(string, blackhole::consume);
    }

    @Benchmark
    public void upliftStringChunked(Blackhole blackhole) {
        chunkedReader.read(string, blackhole::consume);
    }

    @Benchmark
    public void jacksonString(Blackhole blackhole) {
        jacksonReader.<Trade>readValues(string).forEachRemaining(blackhole::consume);
    }

    @Benchmark
    public void upliftStream(Blackhole blackhole) {
        streamReader.read(new ByteArrayInputStream(bytes), blackhole::consume);
    }

    @Benchmark
    public void jacksonStream(Blackhole blackhole) {
        jacksonReader.<Trade>readValues(new ByteArrayInputStream(bytes)).forEachRemaining(blackhole::consume);
    }

    @Benchmark
    public void commonsCsvString(Blackhole blackhole) {
        commonsCsv(new StringReader(string), blackhole::consume);
    }

    @Benchmark
    public void commonsCsvStream(Blackhole blackhole) {
        commonsCsv(new InputStreamReader(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8), blackhole::consume);
    }

    private void commonsCsv(Reader reader, Consumer<Trade> consumer) {
        try (var csv = commonsCsvFormat.parse(reader)) {
            csv.forEach(row -> consumer.accept(trade(row)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /// Fails the trial if the libraries do not read the same records from each input type
    private void verify() {
        var expected = new ArrayList<Trade>();
        bytesReader.read(bytes, expected::add);
        if (expected.size() != rows) {
            throw new IllegalStateException("Expected " + rows + " rows, uplift read " + expected.size());
        }
        Map.<String, Supplier<List<Trade>>>of(
                        "uplift string",
                        () -> collect(rows -> stringReader.read(string, rows::add)),
                        "uplift string chunked",
                        () -> collect(rows -> chunkedReader.read(string, rows::add)),
                        "uplift stream",
                        () -> collect(rows -> streamReader.read(new ByteArrayInputStream(bytes), rows::add)),
                        "uplift nested bytes",
                        () -> collect(rows -> nestedBytesReader.read(bytes, nested -> rows.add(nested.trade()))),
                        "uplift nested stream",
                        () -> collect(rows -> nestedStreamReader.read(
                                new ByteArrayInputStream(bytes), nested -> rows.add(nested.trade()))),
                        "jackson bytes",
                        () -> jacksonReader.<Trade>readValues(bytes).readAll(),
                        "jackson string",
                        () -> jacksonReader.<Trade>readValues(string).readAll(),
                        "jackson stream",
                        () -> jacksonReader
                                .<Trade>readValues(new ByteArrayInputStream(bytes))
                                .readAll(),
                        "commons csv string",
                        () -> collect(rows -> commonsCsv(new StringReader(string), rows::add)),
                        "commons csv stream",
                        () -> collect(rows -> commonsCsv(
                                new InputStreamReader(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8),
                                rows::add)))
                .forEach((name, read) -> {
                    if (!expected.equals(read.get())) {
                        throw new IllegalStateException(name + " read other records than uplift bytes");
                    }
                });
    }

    private static final int QUOTED_EVERY = 4;
    private static final String[] SYMBOLS = {"AAPL", "MSFT", "NHY", "EQNR", "TEL", "DNB", "ORK", "YAR"};
    private static final String[] WORDS = {"buy", "sell", "block", "order", "client", "desk", "market", "limit"};

    /// @param row Cells in the column order of the header row
    private static Trade trade(CSVRecord row) {
        return new Trade(
                Long.parseLong(row.get(0)),
                row.get(1),
                row.get(2),
                Integer.parseInt(row.get(3)),
                Double.parseDouble(row.get(4)),
                Boolean.parseBoolean(row.get(5)));
    }

    private static List<Trade> collect(Consumer<List<Trade>> read) {
        var list = new ArrayList<Trade>();
        read.accept(list);
        return list;
    }

    private static String row(int id, int words, Random random) {
        var spread = words / 2;
        var text = IntStream.range(0, words - spread + random.nextInt(2 * spread + 1))
                .mapToObj(_ -> WORDS[random.nextInt(WORDS.length)])
                .collect(Collectors.joining(" "));
        var description =
                id % QUOTED_EVERY == 0 ? "\"" + text + ", \"\"" + WORDS[random.nextInt(WORDS.length)] + "\"\"\"" : text;
        return String.join(
                ",",
                Long.toString(1_000_000_000L + id),
                SYMBOLS[random.nextInt(SYMBOLS.length)],
                description,
                Integer.toString(1 + random.nextInt(10_000)),
                String.format(Locale.ROOT, "%.2f", 10 + random.nextDouble() * 990),
                Boolean.toString(random.nextBoolean()));
    }
}
