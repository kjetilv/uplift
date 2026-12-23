package com.github.kjetilv.uplift.synchttp.test;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.fail;

import module java.base;

import com.github.kjetilv.uplift.synchttp.HttpCallbackProcessor;
import com.github.kjetilv.uplift.synchttp.Server.Open;
import com.github.kjetilv.uplift.synchttp.Servers;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import jdk.incubator.vector.ByteVector;
import jdk.incubator.vector.VectorSpecies;
import org.junit.jupiter.api.Test;

public class SyncTest {
    @Test
    void vectors() {
        var parsed = """
            foo
            bar
            zot



            sdfsdfsdfsdf
            2345\
            """;
        var byteVector1 = ByteVector.fromArray(SPECIES, parsed.getBytes(), 0);
        var byteVector2 = ByteVector.fromArray(SPECIES, parsed.getBytes(), byteVector1.length());

        var mask1 = byteVector1.eq((byte) '\n');
        var mark2 = byteVector2.eq((byte) '\n');

        assertThat(mask1).hasToString("Mask[...T...T...TTTT.]");
        assertThat(mark2).hasToString("Mask[...........T....]");
    }

    @Test
    void testHttpCallbacks() {
        var handler = new HttpCallbackProcessor(
                (_, callbacks) -> callbacks.status(200).contentLength(5).body("world"));
        switch (Servers.create().run(handler)) {
            case Servers.Result.OK<Open>(var server) -> {
                CompletableFuture<HttpResponse<String>> future;
                try (var httpClient = HttpClient.newHttpClient()) {
                    future = httpClient.sendAsync(
                            HttpRequest.newBuilder(server.uri()).build(), HttpResponse.BodyHandlers.ofString());
                }
                assertThat(future)
                        .succeedsWithin(10, SECONDS)
                        .satisfies(response -> assertThat(response.body()).isEqualTo("world"));

                server.close();
                server.join();
            }
            case Servers.Result.Denied(var address) -> fail("Could not bind to " + address);
        }
    }

    static final VectorSpecies<Byte> SPECIES = ByteVector.SPECIES_PREFERRED;
}
