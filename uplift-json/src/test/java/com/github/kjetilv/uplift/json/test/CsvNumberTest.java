package com.github.kjetilv.uplift.json.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.ReadException;
import com.github.kjetilv.uplift.json.io.Token;
import com.github.kjetilv.uplift.json.io.TokenResolver;
import com.github.kjetilv.uplift.json.io.TokenType;
import com.github.kjetilv.uplift.json.io.csv.CsvTokens;
import com.github.kjetilv.uplift.json.io.pull.Tokens;
import com.github.kjetilv.uplift.json.io.source.ByteInput;
import org.junit.jupiter.api.Test;

/// Number cells must give the same type, value and scale as [BigDecimal#BigDecimal(String)], with or without
/// the fast paths, from an array and from a stream.
class CsvNumberTest {
    @Test
    void numbersMatchBigDecimal() {
        var cells = List.of(
                "0",
                "7",
                "-7",
                "+7",
                "007",
                "-0",
                "999999999999999999",
                "-999999999999999999",
                "1000000000000000000",
                "9223372036854775807",
                "9223372036854775808",
                "-9223372036854775809",
                "0.5",
                "-0.5",
                "+1.25",
                "123.450",
                "007.10",
                "0.0",
                "-0.0",
                "12345678.9012345678",
                "-12345678.9012345678",
                "1234567890.123456789",
                "0.00000000000000001",
                "0.000000000000000001",
                "99999999999999999.9",
                "999999999999999999.9",
                "1.",
                ".5",
                "-.5",
                "1e3",
                "1.5e2",
                "1.5E-2");
        var csv = cells.stream().collect(Collectors.joining("\n", "n\n", "\n"));
        var expected = cells.stream().map(CsvNumberTest::reference).toList();

        assertThat(numbers(CsvTokens.of(csv.getBytes(StandardCharsets.UTF_8), NUMBERS)))
                .isEqualTo(expected);
        assertThat(numbers(CsvTokens.of(ByteInput.of(trickle(csv.getBytes(StandardCharsets.UTF_8))), NUMBERS)))
                .isEqualTo(expected);
    }

    @Test
    void invalidNumbersFail() {
        List.of("1.2.3", "1-2", "--1", "+", "-", ".", "1.5x", "x1", "1 ", " 1", "1e")
                .forEach(cell -> assertThatThrownBy(() ->
                                numbers(CsvTokens.of(("n\n" + cell + "\n").getBytes(StandardCharsets.UTF_8), NUMBERS)))
                        .as(cell)
                        .isInstanceOf(ReadException.class));
    }

    /// Callbacks with the default resolver, where all fields are numbers
    private static final Callbacks NUMBERS = new Callbacks() {
        @Override
        public Optional<TokenResolver> tokenResolver() {
            return Optional.of(TokenResolver.DEFAULT);
        }

        @Override
        public TokenType valueType(Token.Field field) {
            return TokenType.NUMBER;
        }
    };

    /// @return The number as parsed before the fast paths: [Long] or [BigInteger] for scale 0 or less,
    ///     [BigDecimal] otherwise
    private static java.lang.Number reference(String cell) {
        var number = new BigDecimal(cell);
        if (number.scale() > 0) {
            return number;
        }
        var integer = number.toBigIntegerExact();
        return integer.bitLength() < Long.SIZE ? (java.lang.Number) integer.longValueExact() : integer;
    }

    private static List<java.lang.Number> numbers(Tokens tokens) {
        var numbers = new ArrayList<java.lang.Number>();
        while (!tokens.done()) {
            Token token;
            do {
                token = tokens.next();
                if (token instanceof Token.Number(var number)) {
                    numbers.add(number);
                }
            } while (token != Token.END_OBJECT);
        }
        return numbers;
    }

    private static InputStream trickle(byte[] bytes) {
        return new ByteArrayInputStream(bytes) {
            @Override
            public synchronized int read(byte[] b, int off, int len) {
                return super.read(b, off, Math.min(len, 1));
            }
        };
    }
}
