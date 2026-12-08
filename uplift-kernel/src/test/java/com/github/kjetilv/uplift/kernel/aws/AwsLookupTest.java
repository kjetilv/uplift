package com.github.kjetilv.uplift.kernel.aws;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

class AwsLookupTest {

    @Disabled
    @Test
    void shouldFindDefault() {
        assertThat(AwsLookup.get("default")).isPresent();
    }
}
