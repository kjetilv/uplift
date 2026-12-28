package com.github.kjetilv.uplift.json.gen;

import module java.base;

public final class Paths {
    public static Optional<Path> longestCommonPrefix(Stream<Path> paths) {
        return paths.reduce(Paths::accumulate).filter(path -> !path.equals(empty(path)));
    }

    private Paths() {}

    private static Path empty(Path path) {
        return path.getFileSystem().getPath("");
    }

    private static Path accumulate(Path path1, Path path2) {
        return Stream.iterate(path1, Objects::nonNull, Path::getParent)
                .filter(path2::startsWith)
                .findFirst()
                .orElseGet(() -> path1.getFileSystem().getPath(""));
    }
}
