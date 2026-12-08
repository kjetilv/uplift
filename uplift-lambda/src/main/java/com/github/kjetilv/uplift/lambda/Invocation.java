package com.github.kjetilv.uplift.lambda;

import module java.base;
import module java.net.http;

public record Invocation(
        Instant created,
        HttpRequest request,
        Throwable requestFailure,
        boolean aborted,
        Instant updated,
        String id,
        LambdaPayload payload,
        LambdaResult result,
        HttpRequest completionRequest,
        CompletableFuture<HttpResponse<InputStream>> completableFuture,
        HttpResponse<InputStream> completionResponse,
        Throwable responseFailure) {

    public static Invocation none(HttpRequest initRequest, Instant created) {
        return new Invocation(created, initRequest, null, false, null, null, null, null, null, null, null, null);
    }

    public static Invocation create(String id, HttpRequest initRequest, LambdaPayload payload, Instant created) {
        return new Invocation(created, initRequest, null, false, null, id, payload, null, null, null, null, null);
    }

    public static Invocation fatal(Throwable exception, Instant created) {
        return failed(null, created, exception);
    }

    public static Invocation failed(HttpRequest initRequest, Instant created) {
        return failed(initRequest, created, null);
    }

    public static Invocation failed(HttpRequest initRequest, Instant created, Throwable exception) {
        return new Invocation(created, initRequest, exception, true, null, null, null, null, null, null, null, null);
    }

    public Invocation(
            Instant created,
            HttpRequest request,
            Throwable requestFailure,
            boolean aborted,
            Instant updated,
            String id,
            LambdaPayload payload,
            LambdaResult result,
            HttpRequest completionRequest,
            CompletableFuture<HttpResponse<InputStream>> completableFuture,
            HttpResponse<InputStream> completionResponse,
            Throwable responseFailure) {
        this.created = Objects.requireNonNull(created, "created");
        this.request = request;
        this.requestFailure = requestFailure;
        this.aborted = aborted;
        this.updated = updated;
        this.id = id;
        this.payload = payload;
        this.result = result;
        this.completionRequest = completionRequest;
        this.completableFuture = completableFuture;
        this.completionResponse = completionResponse;
        this.responseFailure = responseFailure;
    }

    public Invocation result(Supplier<LambdaResult> result, Throwable requestFailure, InstantSource time) {
        return empty()
                ? this
                : new Invocation(
                        created,
                        request,
                        requestFailure,
                        aborted,
                        time.instant(),
                        id,
                        payload,
                        result.get(),
                        completionRequest,
                        completableFuture,
                        completionResponse,
                        responseFailure);
    }

    public Invocation completionFuture(
            Supplier<CompletableFuture<HttpResponse<InputStream>>> completableFutureSupplier, InstantSource time) {
        return new Invocation(
                created,
                request,
                requestFailure,
                aborted,
                time.instant(),
                id,
                payload,
                result,
                completionRequest,
                empty() ? null : completableFutureSupplier.get(),
                completionResponse,
                responseFailure);
    }

    public boolean empty() {
        return id == null || id.isBlank() || payload == null || aborted;
    }

    Invocation result(Supplier<LambdaResult> result, InstantSource time) {
        return empty()
                ? this
                : new Invocation(
                        created,
                        request,
                        requestFailure,
                        aborted,
                        time.instant(),
                        id,
                        this.payload,
                        result.get(),
                        completionRequest,
                        completableFuture,
                        completionResponse,
                        responseFailure);
    }

    Map<String, Object> toResult() {
        return Optional.ofNullable(result()).map(LambdaResult::toMap).orElseGet(Map::of);
    }

    Duration timeTaken() {
        return Duration.between(created, updated);
    }

    Invocation completed(Supplier<HttpRequest> completionRequest, InstantSource time) {
        return empty()
                ? this
                : new Invocation(
                        created,
                        request,
                        requestFailure,
                        aborted,
                        time.instant(),
                        id,
                        payload,
                        result,
                        empty() ? null : completionRequest.get(),
                        completableFuture,
                        completionResponse,
                        responseFailure);
    }

    CompletableFuture<Invocation> completedAt(InstantSource time) {
        return completableFuture == null
                ? CompletableFuture.completedFuture(this)
                : completableFuture.thenApply(completion -> new Invocation(
                        created,
                        request,
                        requestFailure,
                        aborted,
                        time.instant(),
                        id,
                        payload,
                        result,
                        completionRequest,
                        completableFuture,
                        completion,
                        responseFailure));
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[[" + id + "] "
                + (requestFailure != null
                        ? "requestFailure: " + requestFailure
                        : empty()
                                ? "empty"
                                : payload + " / " + result + " => "
                                        + (responseFailure != null
                                                ? "responseFailure:" + responseFailure
                                                : completionResponse))
                + "]";
    }
}
