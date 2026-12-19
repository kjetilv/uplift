package com.github.kjetilv.uplift.kernel.test.aws;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.kjetilv.uplift.kernel.aws.AwsLookup;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

class AwsLookupTest {
    @Disabled
    @Test
    void shouldFindDefault() {
        assertThat(AwsLookup.get("default")).isPresent();
    }
}
