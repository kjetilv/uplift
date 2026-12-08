package com.github.kjetilv.uplift.edam.test.patterns;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.github.kjetilv.uplift.edam.patterns.Cycles;
import java.util.List;
import org.junit.jupiter.api.Test;

class CyclesTest {

    @Test
    void findNone() {
        var integers = Cycles.find(1, 2, 3, 1, 2, 3, 1, 2, 3, 4);
        assertEquals(List.of(1, 2, 3, 1, 2, 3, 1, 2, 3, 4), integers);
    }

    @Test
    void findSimple() {
        var integers = Cycles.find(1, 2, 3, 1, 2, 3, 1, 2, 3);
        assertEquals(List.of(1, 2, 3), integers);
    }

    @Test
    void findSimpler() {
        var integers = Cycles.find(1, 1, 1, 1);
        assertEquals(List.of(1), integers);
    }
}
