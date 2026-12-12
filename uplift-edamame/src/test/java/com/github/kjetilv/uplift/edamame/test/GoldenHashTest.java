package com.github.kjetilv.uplift.edamame.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import module java.base;

import com.github.kjetilv.uplift.edamame.KeyHandler;
import com.github.kjetilv.uplift.edamame.LeafHasher;
import com.github.kjetilv.uplift.edamame.impl.RecursiveTreeHasher;
import com.github.kjetilv.uplift.hash.HashBuilder;
import com.github.kjetilv.uplift.hash.HashKind;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/// Fixed inputs with recorded hashes. A failure here means the hash format has changed.
///
/// Update the recorded values only if the change is intended. Hashes are not known to be stored anywhere,
/// so a format change has no effect outside a running process.
class GoldenHashTest {

    @TestFactory
    Stream<DynamicTest> goldenHashes() {
        return Stream.concat(
                GOLDEN.stream().map(golden -> test(HashKind.K128, golden.name(), golden.value(), golden.k128())),
                GOLDEN.stream().map(golden -> test(HashKind.K256, golden.name(), golden.value(), golden.k256())));
    }

    private static final List<Golden> GOLDEN = List.of(
            new Golden("string", "foo", "LCwoSlFyo2WkkmTqmXAbpw", "AJzdTjCcAa0ZTP1x7NYQSw8Q-aZ_YnUZL1qTJS3YOsA"),
            new Golden("long", 42L, "FJmmG9amoP5r-vRzU8lEug", "6g9ygxkt5hNLbk6lWXHCbI9-u9X9uWalWKijXcsCqOU"),
            new Golden("int", 42, "JoiEHLdm9kCFVdLwcr3O-g", "GKgyzxIFC0nxT5NP6nJutTgERkP1lmWXB2lOYRCZXPY"),
            new Golden("negativeLong", -1L, "mNxuMMGWo2g8-1tgAWQQxQ", "yVvy3SoVxFyihiTup2Ed2xK-xM-bUYf-q_4GsKYgGWM"),
            new Golden("long16383", 16383L, "c4UNJX-W1hu5JcFC3OBIbA", "ddtqQ9pNS_NLi3lc9iFNc8z9ANoEovwtXCUJCj1H2yc"),
            new Golden("long16384", 16384L, "oN2KUR8_0yX9Qnfhl_Hu1g", "PT03eaeGDWDi_VHukHkLg_Tm0S0D-jp50c3ns7XPda4"),
            new Golden(
                    "longMinus16383", -16383L, "obD6j7bgvBaltP97RUFmmw", "np3-LREPjLIyp6zxe_Xz9TLAwOHLRPmU51bi9uWqsCE"),
            new Golden(
                    "longMinus16384", -16384L, "APCo7GWVXg38rSzYKn7ZiQ", "BUycJ_SENfIfZ-kXl-PRIu_KbCD8Mv0516lulfX0xes"),
            new Golden(
                    "minLong", Long.MIN_VALUE, "dudXSmWN5DyhKoWQ6T3mDA", "a-Xvf2adEX8WsIPrFzgtj0PkfBWbohp6q_ltx6_8SQc"),
            new Golden(
                    "maxLong", Long.MAX_VALUE, "-bV35M7G9OJ5CoNY5NZI8g", "loogeF92qqm7PKK9gZj23dbGFzEly62PwLON53ayBSU"),
            new Golden("negativeInt", -1, "cz1Fut2x81KHPbEhg9Btbw", "yDF4QVNLezjW0B6smmU9Il_Ha0sLpzneD2ydukbZ6ns"),
            new Golden("int16383", 16383, "ghpKRPGWX2UwD1D0N2APvA", "nhRGYai6OoPWPx8rM4rcGIZGqLHseo4lEHvEf3JiTlk"),
            new Golden("int16384", 16384, "TdsWzhhSNUx-2OQLHDmfaA", "nSOVrVzUzM1Dvpde7W1k-ivmG5C5Dok6rBU0K_rb_rE"),
            new Golden(
                    "intMinus16383", -16383, "Fo_i0BmOtfgfDvkwA4IFVg", "ks62Z8RP9scReI00MSXUXWLdWClHeanjvuM5-pu_mr0"),
            new Golden(
                    "intMinus16384", -16384, "VkCBnJDUbh4_O9x4KXkMiA", "qWvukMYfEipKvGmnSV8Jfdp3P9_Wa4GUGPczCU8rfPg"),
            new Golden(
                    "minInt",
                    Integer.MIN_VALUE,
                    "NUmlYuzVxJjdve9BzxMa0Q",
                    "AYPSP9L8gSVL2Is1427b6i_eAL8aLS291vACbpgde_o"),
            new Golden(
                    "maxInt",
                    Integer.MAX_VALUE,
                    "y2LucJlD-XCunEGZ_Q8Prg",
                    "Ba045NxmhEQE9oLPS8l6UiRPPtW0xvlntJkfaVf6VLY"),
            new Golden("short", (short) 42, "0jIIq6F4PLWn52eZzy5jNg", "BUsBFS2ZEsK8u7DCjccM22zJAB7pz0_UX71G0rM-v-E"),
            new Golden(
                    "negativeShort",
                    (short) -1,
                    "i5n5D1Ksyfx3Owlnl_mTPg",
                    "-isX1pWbrGDFZZHOuVxJIfd1OZdoArx90SPxrInfeIA"),
            new Golden(
                    "minShort",
                    Short.MIN_VALUE,
                    "hsY2g1NAL5kwG98YdKewig",
                    "PqK32PLUMoHUF4sqKK_SMp08kACUMl59yAJLkFKAJxM"),
            new Golden(
                    "maxShort",
                    Short.MAX_VALUE,
                    "FrTtn32sDSV6e0BZwrXHrg",
                    "2DMpA8QBfqoVSvSpO-tFp3QzUGWAZdp1ZGWFSCG2eSQ"),
            new Golden("byte", (byte) 42, "igwoEg8t9N97eefbIF995g", "F8IVG06mP-AQUZdUMJPO07mxZSiG97cP_B8pDlP82vM"),
            new Golden(
                    "negativeByte", (byte) -1, "b7qMBXatA6jTWTNH-3eGkA", "UfRRvzxC5VyedtSnuqVlYLhE_ocEC9jfAaVIWxw4B3k"),
            new Golden(
                    "minByte", Byte.MIN_VALUE, "AivrTTkqIZ6sQjz1DAZpwA", "cUpPTZApuTT7ZSvVAE0lXN9T9yYr8RCtfADmi5xpKSA"),
            new Golden(
                    "maxByte", Byte.MAX_VALUE, "UOYtHFQ8uJlsX7FV1p2Nvg", "koSVaA80fe_yz105llXIF5VI5IIx8cBEKf3YZS7BeNM"),
            new Golden(
                    "negativeZeroDouble",
                    -0.0d,
                    "rFcwmJh_HZj5qKRIv4r7fg",
                    "gkrVng8EDz10wX2rymTN3svhHiP4xRgzegoliWaiq2Y"),
            new Golden(
                    "negativeZeroFloat",
                    -0.0f,
                    "Td3tnEXR2E49mQo3QYq72A",
                    "WXDvpGX0MazzeeKafgUVYmNyAgDvIj5L-ORfsxrn7lk"),
            new Golden(
                    "localDateBefore1970",
                    LocalDate.of(1960, 1, 1),
                    "3mtg7XPY6QMF9oaQ1E-H8A",
                    "lFDvPHiuZcOyq0awUdjelP63m_k6ePsVxl2ZlohtDVs"),
            new Golden(
                    "negativeOffsetTime",
                    OffsetTime.of(12, 0, 0, 0, ZoneOffset.ofHours(-5)),
                    "OOS9yK31gSWX2HfZkrZzcg",
                    "8Cju9TpC8mPe7tOl57JjKnIEFmAqlrHUgB0xDwuCI20"),
            new Golden("double", 1.5d, "SsRZeGtu7PY_tMlAETNy1g", "VaZfZ1M0eOSBSUT0gZMNemoyOhgWP5HGkcUySCyPD6k"),
            new Golden("bool", true, "3lCA0wbCPEeCAaH0EndE0g", "wy4AHV617MLWdcP7HIo0s-QQcsspymtwUbC3KwJwHwE"),
            new Golden(
                    "bigDecimal",
                    new BigDecimal("1.50"),
                    "qwJdIf-Z-Sj0fLgHTF4_hA",
                    "FdvFGXKYyOImarXgRXuZqxOl1LmhQQQQZ1aQ_SXodUo"),
            new Golden(
                    "uuid",
                    UUID.fromString("6f1c2d3e-4a5b-4c6d-8e7f-001122334455"),
                    "sPXCMO3UXZdcxQ73m14bVw",
                    "5uNeyLYi7wwlej5coiMq99h_rpqNdWdDJX4QNN9_EqA"),
            new Golden(
                    "instant",
                    Instant.parse("2024-01-01T12:00:00.000000001Z"),
                    "_Vs8LOMi-223_FK7E2qJRg",
                    "NmYCPa_TzGweV9nHGWJ_sULMVnED37TuavnYFuJDWi4"),
            new Golden(
                    "localDate",
                    LocalDate.of(2024, 2, 29),
                    "Bsr5cktxUIjCaF9Wm05i0w",
                    "NsW2IX1ZICdvtfaN_eLPpJKi1MjG2nbzjnGTeKQIrzI"),
            new Golden("emptyList", List.of(), "KYCBeIxRN2bBLY1vCKJC_A", "urQzJF2Eu6lPhr0_i8K9xofR1o8rrKcK_OTG9GROA6c"),
            new Golden("emptyMap", Map.of(), "SrjvJhdaStUl3aRWHCP4FQ", "Rj4eev-AopOCHj8ZcLCvAiaY2p1Vt6zIAI0_WEl7PWY"),
            new Golden(
                    "list", List.of(1L, "a"), "EJ9jaXTKcUrSinBlKYjFcQ", "u0Sj1sJWv5xVjS9QdTICruRKfyaiwvBgTbsFr5maNd0"),
            new Golden(
                    "map",
                    Map.of("a", 1L, "b", List.of("x")),
                    "84Qmj9VojFNflZuX-2zCVw",
                    "FUCekSgW-G3lyMGGRqcRRnQTApmjEOe5zWkoILbVP5c"));

    private static <H extends HashKind<H>> DynamicTest test(H kind, String name, Object value, String digest) {
        return dynamicTest(kind.getClass().getSimpleName() + " " + name, () -> {
            var hasher = new RecursiveTreeHasher<String, H>(
                    () -> HashBuilder.forKind(kind), KeyHandler.defaultHandler(), LeafHasher.create(kind), kind);
            assertThat(hasher.tree(value).hash().digest()).isEqualTo(digest);
        });
    }

    private record Golden(String name, Object value, String k128, String k256) {}
}
