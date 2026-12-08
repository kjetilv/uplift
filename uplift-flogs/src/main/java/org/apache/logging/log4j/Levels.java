package org.apache.logging.log4j;

import module java.base;

final class Levels {

    private Levels() {}

    static final Map<String, Level> LEVELS = new ConcurrentHashMap<>();
}
