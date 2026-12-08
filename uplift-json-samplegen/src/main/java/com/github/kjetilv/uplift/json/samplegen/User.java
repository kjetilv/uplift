package com.github.kjetilv.uplift.json.samplegen;

import module java.base;

import com.github.kjetilv.uplift.json.anno.JsonRecord;
import com.github.kjetilv.uplift.json.anno.Singular;

@JsonRecord(factoryClass = "Users")
public record User(
        String name,
        Integer birthYear,
        Instant birthTime,
        Address address,
        boolean roadWarrior,
        byte maxAge,
        @Singular("alias") List<String> aliases,
        List<Integer> misc,
        Map<String, Object> tags,
        String balance) {

    public record Address(
            String streetName,
            Integer houseNumber,
            Modifier modifier,
            List<Modifier> adjacents,
            Integer code,
            @Singular("rezzie") List<Resident> residents) {

        public record Resident(String name, boolean permanent, UUID uuid, Map<String, Object> properties) {}

        public enum Modifier {
            A,
            B,
            C,
            D,
            E
        }
    }
}
