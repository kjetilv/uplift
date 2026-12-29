package com.github.kjetilv.uplift.json.test.rw;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import module java.base;

import com.github.kjetilv.uplift.json.Callbacks;
import com.github.kjetilv.uplift.json.Csv;
import com.github.kjetilv.uplift.json.callbacks.ValueCallbacks;
import com.github.kjetilv.uplift.json.io.Token;
import com.github.kjetilv.uplift.json.io.TokenResolver;
import com.github.kjetilv.uplift.json.io.TokenType;
import com.github.kjetilv.uplift.json.io.csv.CsvTokens;
import com.github.kjetilv.uplift.json.io.pull.DefaultPullParser;
import com.github.kjetilv.uplift.json.rw.csv.CsvFromObject;
import org.junit.jupiter.api.Test;

class CsvFromObjectTest {

    @Test
    void flatRow() {
        assertSameAsReader("id,code,active\n1,abc,true\n", "{ id 1 code 'abc' active true }");
    }

    @Test
    void stringFieldGetsText() {
        assertSameAsReader("id,code\n1,42\n", "{ id 1 code '42' }");
        assertSameAsReader("id,code\n1,1.50\n", "{ id 1 code '1.50' }");
        assertSameAsReader("id,code\n1,true\n", "{ id 1 code 'true' }");
    }

    @Test
    void emptyCellIsNull() {
        assertSameAsReader("id,code\n1,\n", "{ id 1 code null }");
    }

    @Test
    void unknownColumnIsSkipped() {
        assertSameAsReader("id,other,code\n1,2,abc\n", "{ id 1 code 'abc' }");
    }

    @Test
    void separatedNestedColumnsGiveOneObject() {
        assertSameAsReader(
                "name,id,street,code,zip\nArthur,1,Main,abc,7\n",
                "{ person { name 'Arthur' address { street 'Main' zip 7 } } id 1 code 'abc' }");
    }

    @Test
    void nestedValueWithOnlyNullsIsNull() {
        assertSameAsReader("id,name,street,zip\n1,,,\n", "{ id 1 person null }");
        assertSameAsReader("id,name,street,zip\n1,Arthur,,\n", "{ id 1 person { name 'Arthur' address null } }");
    }

    @Test
    void callbacksWithoutResolverGetEveryColumn() {
        var row = new LinkedHashMap<String, Object>();
        row.put("id", 1L);
        row.put("code", "42");
        row.put("active", true);
        row.put("other", null);
        var result = new AtomicReference<>();

        new CsvFromObject(new ValueCallbacks(result::set)).accept(row);

        assertThat(result.get()).isEqualTo(row);
    }

    @Test
    void wrongTypesFail() {
        assertThatThrownBy(() -> events(Map.of("id", "x")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("`id`");
        assertThatThrownBy(() -> events(Map.of("active", 1L)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("`active`");
        assertThatThrownBy(() -> events(Map.of("code", List.of("a"))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("`code`");
    }

    /// The CSV reader accepts this cell for a number field, but the plain map has a string
    @Test
    void numberTextFails() {
        var row = Csv.Io.strings().maps("id\n007\n").findFirst().orElseThrow();

        assertThat(row).isEqualTo(Map.of("id", "007"));
        assertThatThrownBy(() -> events(row))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("007");
    }

    @Test
    void onlyMapsAreRows() {
        assertThatThrownBy(() -> events(List.of(1L))).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> events(null)).isInstanceOf(IllegalStateException.class);
    }

    /// The plain map of a row gives the same calls as the CSV reader gives for the row
    private static void assertSameAsReader(String csv, String expected) {
        var read = new ArrayList<String>();
        var callbacks = new Recorder(null, ROW, read);
        new DefaultPullParser().pull(CsvTokens.of(csv.getBytes(UTF_8), callbacks), callbacks);

        assertThat(String.join(" ", read)).describedAs("reader").isEqualTo(expected);
        assertThat(events(Csv.Io.strings().maps(csv).findFirst().orElseThrow()))
                .describedAs("map")
                .isEqualTo(expected);
    }

    private static String events(Object row) {
        var events = new ArrayList<String>();
        new CsvFromObject(new Recorder(null, ROW, events)).accept(row);
        return String.join(" ", events);
    }

    private static final Map<String, Object> ADDRESS = Map.of("street", TokenType.STRING, "zip", TokenType.NUMBER);
    private static final Map<String, Object> PERSON = Map.of("name", TokenType.STRING, "address", ADDRESS);
    private static final Map<String, Object> ROW =
            Map.of("id", TokenType.NUMBER, "code", TokenType.STRING, "active", TokenType.BOOL, "person", PERSON);

    /// Records the calls. A type is a [TokenType], or a map with the types of a nested value
    private static final class Recorder implements Callbacks {
        private final Recorder parent;
        private final Map<String, Object> types;
        private final List<String> events;
        private Token.Field current;

        private Recorder(Recorder parent, Map<String, Object> types, List<String> events) {
            this.parent = parent;
            this.types = types;
            this.events = events;
        }

        @Override
        public Callbacks objectStarted() {
            events.add("{");
            return current == null ? this : nested(current);
        }

        @Override
        public Callbacks field(Token.Field token) {
            current = token;
            return add(token.value());
        }

        @Override
        public Callbacks objectEnded() {
            add("}");
            return parent == null ? this : parent;
        }

        @Override
        public Callbacks string(Token.Str str) {
            return add("'" + str.value() + "'");
        }

        @Override
        public Callbacks number(Token.Number number) {
            return add(number.number().toString());
        }

        @Override
        public Callbacks bool(boolean bool) {
            return add(String.valueOf(bool));
        }

        @Override
        public Callbacks nuul() {
            return add("null");
        }

        @Override
        public Optional<TokenResolver> tokenResolver() {
            return Optional.of(TokenResolver.DEFAULT);
        }

        @Override
        public TokenType valueType(Token.Field field) {
            return switch (types.get(field.value())) {
                case TokenType type -> type;
                case Map<?, ?> _ -> TokenType.BEGIN_OBJECT;
                case null, default -> null;
            };
        }

        @Override
        public List<Token.Field> nestedFields() {
            return types.keySet().stream()
                    .map(Token.Field::new)
                    .filter(field -> valueType(field) == TokenType.BEGIN_OBJECT)
                    .toList();
        }

        @Override
        @SuppressWarnings("unchecked")
        public Callbacks nested(Token.Field field) {
            return new Recorder(this, (Map<String, Object>) types.get(field.value()), events);
        }

        private Callbacks add(String event) {
            events.add(event);
            return this;
        }
    }
}
