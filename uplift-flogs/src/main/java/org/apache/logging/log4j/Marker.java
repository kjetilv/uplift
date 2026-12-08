package org.apache.logging.log4j;

/// Log4j markers. Flogs does not use markers when it logs.
@SuppressWarnings("unused")
public interface Marker {
    Marker addParents(Marker... markers);

    String getName();

    Marker[] getParents();

    Marker setParents(Marker... markers);

    boolean hasParents();

    boolean isInstanceOf(String name);

    boolean isInstanceOf(Marker m);

    boolean remove(Marker marker);

    int hashCode();

    boolean equals(Object obj);
}
