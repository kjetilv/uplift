package com.github.kjetilv.uplift.json.samplegen.test;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.kjetilv.uplift.json.Json;
import com.github.kjetilv.uplift.json.io.TokenResolver;
import com.github.kjetilv.uplift.json.io.objects.ObjectTokens;
import com.github.kjetilv.uplift.json.io.pull.DefaultPullParser;
import com.github.kjetilv.uplift.json.rw.RW;
import com.github.kjetilv.uplift.json.samplegen.Users;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

/// Generated callbacks find a field by identity, so the tokens must have the field instances of the callbacks
class ObjectTokensRecordTest {
    // language=json
    private static final String JSON = """
        {
          "name": "Kjetil",
          "birthYear": 1973,
          "unknown": "gurba",
          "unknownObject": { "name": "gurba", "list": [ { "name": "x" }, [], 1 ] },
          "unknownArray": [ [ 1 ], { "name": "x" } ],
          "address": {
            "streetName": "None Street",
            "houseNumber": 1729,
            "modifier": "B",
            "adjacents": [ "C", "D" ],
            "unknown": {},
            "residents": [
              { "name": "foo", "permanent": true, "properties": { "a": [ 1, { "b": null } ] } },
              { "name": "bar", "permanent": false }
            ]
          },
          "roadWarrior": true,
          "maxAge": 80,
          "aliases": [ "x", "y" ],
          "misc": [ 1, 2, 3 ],
          "tags": { "unknown": "kept", "name": [ 1, 2 ] }
        }
        """;

    @Test
    void jsonRecordIsEqualToRecordFromJson() {
        var map = Json.Io.strings().map(JSON);

        var user = read(map, Users.INSTANCE);

        assertThat(user.name()).isEqualTo("Kjetil");
        assertThat(user.address().residents()).hasSize(2);
        assertThat(user.tags()).containsEntry("unknown", "kept");
        assertThat(user).isEqualTo(Users.INSTANCE.jsonStringReader().read(JSON));
    }

    @Test
    void jsonRecordIsEqualToRecordFromMap() {
        Map<String, Object> map = Map.of("name", "Kjetil", "maxAge", 80, "address", Map.of("streetName", "None"));

        assertThat(read(map, Users.INSTANCE)).isEqualTo(Users.INSTANCE.read(map));
    }

    @Test
    void csvRecords() {
        var rows = List.of(
                Map.of(
                        "id",
                        1,
                        "note",
                        "n",
                        "person",
                        Map.of("name", "A", "address", Map.of("street", "S", "zip_code", 123))),
                Map.of("id", 2));

        assertThat(rows.stream().map(row -> read(row, CsvNestedRowRW.INSTANCE)))
                .containsExactly(
                        new CsvNestedRow(1, new CsvNestedRow.Person("A", new CsvNestedRow.Address("S", 123)), "n"),
                        new CsvNestedRow(2, null, null));
    }

    private static <R extends Record> R read(Object object, RW<R> rw) {
        var reference = new AtomicReference<R>();
        var callbacks = rw.callbacks().apply(reference::set);
        var tokens = new ObjectTokens(object, TokenResolver.orDefault(callbacks));
        new DefaultPullParser().pull(tokens, callbacks);
        assertThat(tokens.done()).isTrue();
        return reference.get();
    }
}
