package com.github.kjetilv.uplift.json.samplegen.test;

import static org.junit.jupiter.api.Assertions.fail;

import com.github.kjetilv.uplift.json.samplegen.Users;
import com.github.kjetilv.uplift.synchttp.HttpCallbackProcessor;
import com.github.kjetilv.uplift.synchttp.Server;
import com.github.kjetilv.uplift.synchttp.Servers;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;

public class HttpTest {
    @Test
    void testHttpCallbacksStreamBody() throws Exception {
        var handler = new HttpCallbackProcessor((_, callbacks) -> callbacks
                .status(200)
                .channel(channel -> {
                    var writer = Users.INSTANCE.jsonChunkedChannelWriter(50);
                    writer.write(IOTest.USER, channel);
                }));

        switch (Servers.create().run(handler)) {
            case Servers.Result.OK(Server.Open run) -> {
                try (var httpClient = HttpClient.newHttpClient()) {
                    var response = httpClient.send(
                            HttpRequest.newBuilder(run.uri()).build(), HttpResponse.BodyHandlers.ofString());
                }

                run.close();
                run.join();
            }
            case Servers.Result.Denied(var address) -> fail("Could not bind to " + address);
        }
    }
}
