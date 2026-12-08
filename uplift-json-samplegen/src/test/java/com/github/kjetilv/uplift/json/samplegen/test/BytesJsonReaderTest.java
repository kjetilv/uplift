package com.github.kjetilv.uplift.json.samplegen.test;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.kjetilv.uplift.json.events.BytesJsonReader;
import com.github.kjetilv.uplift.json.samplegen.User;
import com.github.kjetilv.uplift.json.samplegen.Users;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

public class BytesJsonReaderTest {

    @Test
    void testJsonReader() {
        var uuid = UUID.randomUUID();
        var json =
                // language=json
                """
                {
                  "name": "Kjetil",
                  "birthYear": 1973,
                  "roadWarrior": true,
                  "aliases": ["MrX", "Foo"],
                  "misc": [50, 60, 70],
                  "balance": "123.23",
                  "address": {
                    "streetName": "\\"None\\" Street",
                    "houseNumber": 1729,
                    "modifier": "B",
                    "adjacents": [ "C" ],
                    "code": 1450,
                    "residents": [
                      {
                        "name": "foo",
                        "permanent": true,
                        "properties": {
                          "zip": "zot"
                        }
                      },
                      {
                        "name": "bar",
                        "permanent": false,
                        "uuid": "%s",
                        "properties": {
                          "foo": "bar",
                          "zip": true,
                          "zot": 42
                        }
                      }
                    ]
                  },
                  "maxAge": 127
                }
                """.formatted(uuid);

        var reader = new BytesJsonReader<>(Users.INSTANCE.callbacks());
        var user = reader.read(json.getBytes(StandardCharsets.UTF_8));

        var rwRead = Users.INSTANCE.bytesReader().read(json.getBytes());
        assertThat(rwRead.name()).isEqualTo("Kjetil");

        Users.INSTANCE.stringWriter().write(user);
        //        User read = reader.read(LineSegments.of(written));
        //        assertThat(read).isEqualTo(user);
        var expected = new User(
                "Kjetil",
                1973,
                null,
                new User.Address(
                        "\"None\" Street",
                        1729,
                        User.Address.Modifier.B,
                        List.of(User.Address.Modifier.C),
                        1450,
                        List.of(
                                new User.Address.Resident("foo", true, null, new LinkedHashMap<>() {

                                    {
                                        put("zip", "zot");
                                    }
                                }),
                                new User.Address.Resident("bar", false, uuid, new LinkedHashMap<>() {

                                    {
                                        put("foo", "bar");
                                        put("zip", true);
                                        put("zot", 42);
                                    }
                                }))),
                true,
                (byte) 127,
                List.of("MrX", "Foo"),
                List.of(50, 60, 70),
                null,
                "123.23");
        assertThat(rwRead.toString()).isEqualTo(expected.toString());
        assertThat(rwRead.name()).isEqualTo("Kjetil");
        //        assertThat(user).isEqualTo(
        //            expected
        //        );
    }
}
