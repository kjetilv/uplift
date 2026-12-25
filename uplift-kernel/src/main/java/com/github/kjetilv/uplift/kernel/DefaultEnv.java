package com.github.kjetilv.uplift.kernel;

import com.github.kjetilv.uplift.util.Maps;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.regex.Pattern;

final class DefaultEnv implements Env {
    static Optional<AwsAuth> get(String profile) {
        var credentials =
                Path.of(System.getProperty("user.home")).resolve(".aws").resolve("credentials");
        try (var lines = Files.lines(credentials)
                .map(String::trim)
                .dropWhile(notStartOf(profile))
                .skip(1)
                .takeWhile(DefaultEnv::isProfile)) {
            var auths = Maps.indexBy(lines.toList(), line -> line.substring(0, line.lastIndexOf(' ')));
            return Maps.get(auths, key -> key.startsWith("aws_access_key_id"))
                    .findFirst()
                    .flatMap(key -> Maps.get(auths, accessKey -> accessKey.startsWith("aws_secret_access_key"))
                            .findFirst()
                            .map(value -> new AwsAuth(valueOf(key), valueOf(value))));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    @SuppressWarnings("HttpUrlsUsage")
    public URI awsLambdaUri() {
        return URI.create("http://" + awsLambdaRuntimeApi() + "/2018-06-01/runtime/invocation/next");
    }

    @Override
    public String awsLambdaRuntimeApi() {
        return EnvLookup.maybeGet("AWS_LAMBDA_RUNTIME_API").orElse("localhost:9001");
    }

    @Override
    public String accessKey(String profile) {
        return Optional.ofNullable(EnvLookup.get("aws.accessKeyId", "AWS_ACCESS_KEY_ID"))
                .or(() -> get(profile).map(AwsAuth::key))
                .orElseThrow(() -> new IllegalStateException("No access key found"));
    }

    @Override
    public String secretKey(String profile) {
        return Optional.ofNullable(EnvLookup.get("aws.secretAccessKey", "AWS_SECRET_ACCESS_KEY"))
                .or(() -> get(profile).map(AwsAuth::secret))
                .orElseThrow(() -> new IllegalStateException("No secret key found"));
    }

    @Override
    public String sessionToken() {
        return EnvLookup.get(null, "AWS_SESSION_TOKEN");
    }

    private static final Pattern SPLIT = Pattern.compile("\\s*=\\s*");

    private static String valueOf(String value) {
        var pair = SPLIT.split(value, 2);
        if (pair.length == 2) {
            return pair[1];
        }
        throw new IllegalArgumentException("Not a good pair: " + value);
    }

    private static Predicate<String> notStartOf(String profile) {
        var prefix = profile == null || profile.isBlank() ? "[default]" : "[" + profile + "]";
        return line -> !line.startsWith(prefix);
    }

    private static boolean isProfile(String line) {
        return !line.startsWith("[") && !line.isBlank();
    }

    public static record AwsAuth(String key, String secret) {
        public AwsAuth {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(secret, "secret");
        }
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[]";
    }
}
