package com.github.kjetilv.uplift.json.gen.test;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.kjetilv.uplift.json.gen.Paths;
import java.nio.file.Path;
import java.util.Arrays;
import org.assertj.core.api.OptionalAssert;
import org.junit.jupiter.api.Test;

class PathsTest {

    @Test
    void trivialCommonPaths() {
        assertPrefix("foo/bar", "foo/bar").hasValueSatisfying(path -> is(path, "foo/bar"));
    }

    @Test
    void longerCommonPaths() {
        assertPrefix("foo/bar/zot", "foo/bar").hasValueSatisfying(path -> is(path, "foo/bar"));
    }

    @Test
    void longerCommonPaths2() {
        assertPrefix("foo/bar/tip/top/zot", "foo/bar/tip/tipperary")
                .hasValueSatisfying(path -> is(path, "foo/bar/tip"));
    }

    @Test
    void noCommonPaths() {
        assertPrefix("zot/bar/zot", "foo/bar").isEmpty();
    }

    private static void is(Path path, String prefix) {
        assertThat(path).isEqualTo(Path.of(prefix));
    }

    private static OptionalAssert<Path> assertPrefix(String... paths) {
        var rStream = Arrays.stream(paths).map(Path::of);
        return assertThat(Paths.longestCommonPrefix(rStream));
    }
}
