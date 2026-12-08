package org.slf4j;

@FunctionalInterface
@SuppressWarnings("unused")
public interface IMarkerFactory {
    default boolean detachMarker(String name) {
        return false;
    }

    default boolean exists(String name) {
        return false;
    }

    default Marker getDetachedMarker(String name) {
        return getMarker(name);
    }

    Marker getMarker(String name);
}
