package com.github.kjetilv.uplift.synchttp.jmh;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.github.kjetilv.uplift.synchttp.HttpCallbackProcessor;
import com.github.kjetilv.uplift.synchttp.Server;
import com.github.kjetilv.uplift.synchttp.Servers;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.TearDown;
import org.openjdk.jmh.annotations.Warmup;

@Fork(1)
@Warmup(iterations = 3, time = 5)
@Measurement(iterations = 5, time = 5)
@State(Scope.Benchmark)
public class HttpBenchmark {
    private HttpClient httpClient;
    private NettyServer nettyServer;
    private URI nettyUri;
    private Server.Open upliftServer;
    private URI upliftUri;

    @Benchmark
    public HttpResponse<String> netty() throws Exception {
        return httpClient.send(HttpRequest.newBuilder(nettyUri).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    @Setup(Level.Trial)
    public void setup() {
        var handler = new HttpCallbackProcessor((_, callback) -> callback.status(200)
                .contentType("text/plain; charset=UTF-8")
                .contentLength(RESPONSE_BODY.length)
                .body(RESPONSE_BODY));
        upliftServer = Servers.create().open(handler);
        upliftUri = upliftServer.uri();

        nettyServer = new NettyServer(RESPONSE_BODY);
        nettyUri = URI.create("http://127.0.0.1:" + nettyServer.port());

        httpClient = HttpClient.newHttpClient();
    }

    @TearDown(Level.Trial)
    public void tearDown() {
        httpClient.close();
        upliftServer.close();
        nettyServer.close();
    }

    @Benchmark
    public HttpResponse<String> upliftSynchttp() throws Exception {
        return httpClient.send(HttpRequest.newBuilder(upliftUri).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private static final byte[] RESPONSE_BODY = "Hello, World!".getBytes(UTF_8);
}
