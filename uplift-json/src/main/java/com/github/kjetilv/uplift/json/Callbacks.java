package com.github.kjetilv.uplift.json;

import module java.base;

import com.github.kjetilv.uplift.json.io.Token;
import com.github.kjetilv.uplift.json.io.TokenResolver;
import com.github.kjetilv.uplift.json.io.TokenType;

@SuppressWarnings("unused")
public interface Callbacks {
    default Callbacks objectStarted() {
        return this;
    }

    default Callbacks field(Token.Field token) {
        return this;
    }

    default Callbacks objectEnded() {
        return this;
    }

    default Callbacks arrayStarted() {
        return this;
    }

    default Callbacks string(Token.Str str) {
        return this;
    }

    default Callbacks number(Token.Number number) {
        return this;
    }

    default Callbacks bool(boolean bool) {
        return this;
    }

    default Callbacks nuul() {
        return this;
    }

    default Callbacks arrayEnded() {
        return this;
    }

    default Callbacks line() {
        return this;
    }

    default Optional<TokenResolver> tokenResolver() {
        return Optional.empty();
    }

    /// Type of value expected for a field. Used for formats where values have no type of their own, such as
    /// CSV.
    ///
    /// @param field Field, as resolved by [#tokenResolver()]
    /// @return [TokenType#STRING], [TokenType#NUMBER] or [TokenType#BOOL] for single values,
    ///     [TokenType#BEGIN_OBJECT] for nested values, or null if the field is not known
    default TokenType valueType(Token.Field field) {
        return null;
    }

    /// Fields with nested values, in declaration order. Used with [#nested(Token.Field)] to find the fields of
    /// nested values, for formats that write them as flat columns, such as CSV.
    ///
    /// @return Fields with [TokenType#BEGIN_OBJECT] as [value type][#valueType(Token.Field)]
    default List<Token.Field> nestedFields() {
        return List.of();
    }

    /// Callbacks for the value of a nested field. Creating them has no effect on this object.
    ///
    /// @param field A field from [#nestedFields()]
    /// @return Callbacks for the nested value, or null if the field has no nested value
    default Callbacks nested(Token.Field field) {
        return null;
    }
}
