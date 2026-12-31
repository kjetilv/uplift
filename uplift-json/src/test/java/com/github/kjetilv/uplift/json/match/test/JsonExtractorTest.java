package com.github.kjetilv.uplift.json.match.test;

import static com.github.kjetilv.uplift.json.match.Structures.*;
import static com.github.kjetilv.uplift.json.match.Structures.ArrayStrategy.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.MAP;

import org.junit.jupiter.api.Test;

public class JsonExtractorTest {
    @Test
    void canExtractSimple() {
        var main = JsonDings.json(
                // language=json
                """
                {
                  "foo": {
                    "bar": {
                      "zot": 42,
                      "arrs": [
                        {
                          "key": "a",
                          "val": 1
                        },
                        {
                          "key": "b",
                          "val":2
                        }
                      ]
                    },
                    "zip": true,
                    "more": "stuff"
                  },
                  "qos": 1.5
                }
                """);

        var structureMatcher = matcher(main, MAPS, EXACT);
        var extractor = extractor(main, MAPS);
        var differ = differ(main, MAPS);

        var mask = JsonDings.json(
                // language=json
                """
                {
                  "foo": {
                    "bar": {
                      "zot": 43,
                      "arrs":
                        [
                          null,
                          {
                            "key": "a",
                            "val": 2
                          },
                          {
                          }
                        ]
                    },
                    "zip": true
                  },
                  "qos": 1.5
                }
                """);

        var singleMask = JsonDings.json(
                // language=json
                """
                {
                  "foo": {
                     "bar": {
                       "zot": null
                     }
                  }
                }
                """);
        var extract = extractor.extract(mask);
        var singleExtract = extractor.extract(singleMask);

        assertThat(singleExtract)
                .hasValueSatisfying(e -> assertThat(e)
                        .asInstanceOf(MAP)
                        .hasEntrySatisfying(
                                "foo",
                                fooValue -> assertThat(fooValue)
                                        .asInstanceOf(MAP)
                                        .hasEntrySatisfying(
                                                "bar",
                                                barValue -> assertThat(barValue)
                                                        .asInstanceOf(MAP)
                                                        .hasEntrySatisfying(
                                                                "zot",
                                                                zotValue -> assertThat(zotValue)
                                                                        .isEqualTo(42L)))));

        assertThat(extract).hasValueSatisfying(subset -> {
            assertThat(structureMatcher.contains(subset)).isTrue();
            var match = matcher(subset, MAPS, EXACT).match(mask);
            IO.println("\nPathways\n");
            match.pathways().stream().flatMap(probe -> probe.lines("", "  ")).forEach(IO::println);
            IO.println("\nStructure\n");
            IO.println("  " + main);
            IO.println("\nMask\n");
            IO.println("  " + mask);
            IO.println("\nSubset\n");
            IO.println("  " + subset);
            IO.println("\nLeaves\n");
            match.leaves().map(l -> "  " + l).forEach(IO::println);
        });

        var subdiff = differ.subdiff(mask);
        //        IO.println(subdiff);

        subdiff.forEach((jsonNodePointer, jsonNodeDiff) -> IO.println(jsonNodePointer + " -> " + jsonNodeDiff));

        assertThat(differ.diff(mask)).hasValueSatisfying(IO::println);
    }
}
