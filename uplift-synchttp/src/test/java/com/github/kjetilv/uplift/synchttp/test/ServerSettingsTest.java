package com.github.kjetilv.uplift.synchttp.test;

import static com.github.kjetilv.uplift.synchttp.test.TestConnections.get;
import static com.github.kjetilv.uplift.synchttp.test.TestConnections.halfClosedExchange;
import static org.assertj.core.api.Assertions.assertThat;

import module java.base;

import com.github.kjetilv.uplift.synchttp.HttpCallbackProcessor;
import com.github.kjetilv.uplift.synchttp.HttpHandler;
import com.github.kjetilv.uplift.synchttp.ServerSettings;
import com.github.kjetilv.uplift.synchttp.Servers;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;

class ServerSettingsTest {
    @Test
    void defaults() {
        Assertions.assertThat(ServerSettings.DEFAULT.readTimeout()).isEqualTo(Duration.ofSeconds(60));
        assertThat(ServerSettings.DEFAULT.backlog()).isEqualTo(1024);
    }

    @Test
    void invalidValuesGiveDefaults() {
        assertThat(new ServerSettings(Duration.ZERO, 0)).isEqualTo(ServerSettings.DEFAULT);
        assertThat(new ServerSettings(Duration.ofSeconds(-1), -5)).isEqualTo(ServerSettings.DEFAULT);
    }

    @Test
    void withers() {
        var settings = ServerSettings.DEFAULT.withBacklog(4096).withReadTimeout(Duration.ofSeconds(5));
        assertThat(settings.backlog()).isEqualTo(4096);
        assertThat(settings.readTimeout()).isEqualTo(Duration.ofSeconds(5));
    }

    @Test
    void serverWithBacklog() {
        var address = new InetSocketAddress(InetAddress.getLoopbackAddress(), 0);
        var settings = ServerSettings.DEFAULT.withBacklog(10);
        HttpHandler handler =
                (_, callback) -> callback.status(200).contentLength(2).body("ok");
        try (var server = Servers.create(address, settings).open(new HttpCallbackProcessor(handler))) {
            assertThat(halfClosedExchange(server, get("/"))).endsWith("\r\n\r\nok");
        }
    }
}
