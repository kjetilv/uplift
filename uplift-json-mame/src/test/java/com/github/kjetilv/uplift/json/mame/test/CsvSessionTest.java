package com.github.kjetilv.uplift.json.mame.test;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.kjetilv.uplift.json.Csv;
import com.github.kjetilv.uplift.json.mame.MemoizingJsonSessions;
import org.junit.jupiter.api.Test;

/// [Csv.Io] with a memoizing session gives shared instances for equal lines, also between reads
class CsvSessionTest {

    @Test
    void equalLinesAreShared() {
        var csv = Csv.Io.strings(MemoizingJsonSessions.create128());

        var maps = csv.maps("""
            a,b
            1,x
            2,y
            1,x
            """).toList();
        assertThat(maps.get(0)).isEqualTo(maps.get(2)).isSameAs(maps.get(2)).isNotSameAs(maps.get(1));

        var lists = csv.lists("""
            1,x
            2,y
            1,x
            """).toList();
        assertThat(lists.get(0)).isEqualTo(lists.get(2)).isSameAs(lists.get(2));
    }

    @Test
    void equalLinesAreSharedBetweenReads() {
        var csv = Csv.Io.strings(MemoizingJsonSessions.create128());
        var first = csv.maps("a,b\n1,x\n").toList();
        var second = csv.maps("b,a\nx,1\n").toList();
        assertThat(first.getFirst()).isSameAs(second.getFirst());
    }
}
