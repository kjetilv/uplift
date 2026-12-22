package com.github.kjetilv.uplift.lambda;

import static com.github.kjetilv.uplift.lambda.Utils.printBody;

import module java.base;

import com.github.kjetilv.uplift.kernel.io.BytesIO;
import com.github.kjetilv.uplift.util.Maps;

@SuppressWarnings("unused")
public record LambdaPayload(
        String method,
        String path,
        Map<String, String> queryParameters,
        Map<String, String> headers,
        String body,
        Map<?, ?> source) {
    public static LambdaPayload parse(String json) {
        return payload(json, RequestOutRW.INSTANCE.jsonStringReader().read(json));
    }

    public static LambdaPayload parse(InputStream json) {
        return payload(json, RequestOutRW.INSTANCE.jsonStreamReader().read(json));
    }

    public LambdaPayload {
        queryParameters = queryParameters == null || queryParameters.isEmpty()
                ? Collections.emptyMap()
                : Map.copyOf(queryParameters);
        headers = headers == null || headers.isEmpty() ? Collections.emptyMap() : Map.copyOf(headers);
        source = source == null || source.isEmpty() ? Collections.emptyMap() : Map.copyOf(source);
    }

    public boolean isPost() {
        return isMethod("POST");
    }

    public String path(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            return path;
        }
        if (path.equals(prefix)) {
            return BLANK;
        }
        if (path.startsWith(prefix)) {
            return path.substring(prefix.length());
        }
        throw new IllegalArgumentException(this + " is not prefixed with " + prefix);
    }

    public boolean isPrefixed(String method, String path) {
        return this.method.equalsIgnoreCase(method) && this.path.startsWith(path.toLowerCase(Locale.ROOT));
    }

    public boolean isExactly(String method, String path) {
        return method.equalsIgnoreCase(this.method) && isExactly(path);
    }

    public boolean isExactly(String path) {
        return path.equalsIgnoreCase(this.path);
    }

    public Optional<String> pathParam(String pattern, String name) {
        return Params.param(path, pattern, name);
    }

    public String queryParam(String key) {
        return stringVal(queryParameters, key);
    }

    public Optional<String> header(String header) {
        return headers.entrySet().stream()
                .filter(entry -> String.valueOf(entry.getKey()).equalsIgnoreCase(header))
                .map(Map.Entry::getValue)
                .map(String::valueOf)
                .findFirst();
    }

    public String body() {
        return body;
    }

    @SuppressWarnings("SameParameterValue")
    private boolean isMethod(String method) {
        return method != null && method.equalsIgnoreCase(this.method);
    }

    private static final String BLANK = "";

    private static LambdaPayload payload(Object json, RequestOut req) {
        var version = req.version();
        if (version == null) {
            return lambda10(req);
        }
        return switch (version) {
            case "1.0" -> lambda10(req);
            case "2.0" -> lambda20(req);
            default -> throw new IllegalArgumentException("Unknown version: " + json);
        };
    }

    private static LambdaPayload lambda10(RequestOut req) {
        return new LambdaPayload(
                req.httpMethod(),
                req.path(),
                Maps.mapValues(req.queryStringParameters(), String::valueOf),
                Maps.mapValues(req.headers(), String::valueOf),
                reqBody(req),
                null);
    }

    private static LambdaPayload lambda20(RequestOut req) {
        return new LambdaPayload(
                req.requestContext().http().method(),
                req.requestContext().http().path(),
                Maps.mapValues(req.queryStringParameters(), String::valueOf),
                Maps.mapValues(req.headers(), String::valueOf),
                reqBody(req),
                null);
    }

    private static String reqBody(RequestOut req) {
        if (req.body() == null || req.body().isEmpty()) {
            return null;
        }
        return req.isBase64Encoded() ? base64(req.body()) : req.body();
    }

    private static <V> String stringVal(Map<?, ? super V> map, String key) {
        var value = map.get(key);
        if (value != null) {
            return value.toString().trim();
        }
        throw new IllegalArgumentException(
                "No string field `" + key + "`" + (map.isEmpty() ? ", no query params" : " in query params: " + map));
    }

    private static String base64(String bodyString) {
        return BytesIO.stringFromBase64(bodyString);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + method + " " + path
                + (queryParameters == null || queryParameters.isEmpty() ? BLANK : "﹖" + queryParameters)
                + (body == null || body.isBlank() ? BLANK : " ⨁ " + printBody(body))
                + "]]";
    }
}
