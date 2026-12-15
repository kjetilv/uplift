package com.github.kjetilv.uplift.jmh;

import com.github.kjetilv.uplift.json.anno.CsvRecord;

/// One row of the CSV benchmark data, as a record with nested records, see [CsvReadBenchmark]. Has the same
/// columns as [Trade].
@CsvRecord
public record NestedTrade(long id, Order order, boolean settled) {

    /// @return The same values as a [Trade]
    public Trade trade() {
        return new Trade(
                id,
                order.symbol(),
                order.description(),
                order.fill().quantity(),
                order.fill().price(),
                settled);
    }

    public record Order(String symbol, String description, Fill fill) {}

    public record Fill(int quantity, double price) {}
}
