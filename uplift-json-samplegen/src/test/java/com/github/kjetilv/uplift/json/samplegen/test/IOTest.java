package com.github.kjetilv.uplift.json.samplegen.test;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

import com.github.kjetilv.uplift.json.samplegen.User;
import com.github.kjetilv.uplift.json.samplegen.Users;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.channels.Channels;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class IOTest {
    public static final User USER = new User(
            "Kjetil",
            1973,
            Instant.ofEpochMilli(100L),
            new User.Address(
                    "\"None\" Street",
                    1729,
                    User.Address.Modifier.B,
                    List.of(User.Address.Modifier.C),
                    1450,
                    List.of(
                            new User.Address.Resident("foo", true, null, Map.of("zip", "zot")),
                            new User.Address.Resident("bar", false, UUID.randomUUID(), Map.of("foo", "bar")))),
            true,
            (byte) 127,
            List.of("MrX", "Foo"),
            List.of(50, 60, 70),
            Stream.of(Map.entry("good", "evil"), Map.entry("1", 2L), Map.entry("foo", true))
                    .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (o, _) -> o, LinkedHashMap::new)),
            "123.23");

    @Test
    void channels() throws IOException {
        var writer = Users.INSTANCE.jsonChannelWriter(64);
        var baos = new ByteArrayOutputStream();
        try (var channel = Channels.newChannel(baos)) {
            writer.write(USER, channel);
        }
        var userJson = baos.toString();
        User user;
        try {
            user = Users.INSTANCE.jsonStringReader().read(userJson);
        } catch (Exception e) {
            throw new IllegalStateException(userJson, e);
        }
        assertThat(user).isEqualTo(USER);
    }

    @Test
    void files() {
        var writer = Users.INSTANCE.jsonFileWriter();
        var path = writer.write(USER);

        var user = Users.INSTANCE.jsonFileReader().read(path);
        assertThat(user).isEqualTo(USER);
    }

    @Test
    void testChunked() throws IOException {
        var instance = Users.INSTANCE;
        var writer = instance.jsonChunkedChannelWriter(50);
        var baos = new ByteArrayOutputStream();
        try (var channel = Channels.newChannel(baos)) {
            writer.write(USER, channel);
        }
        var userJson = baos.toString();
        assertThat(userJson).isNotBlank();
    }
}
