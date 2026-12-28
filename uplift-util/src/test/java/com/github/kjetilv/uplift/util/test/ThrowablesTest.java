package com.github.kjetilv.uplift.util.test;

import static org.assertj.core.api.Assertions.assertThat;

import module java.base;

import com.github.kjetilv.uplift.util.Throwables;
import org.junit.jupiter.api.Test;

class ThrowablesTest {
    @Test
    void clientFailureIsFoundInCauses() {
        assertThat(Throwables.clientFailure(new IOException("Broken pipe"))).isTrue();
        assertThat(Throwables.clientFailure(new IllegalStateException("x", new IOException("Connection reset"))))
                .isTrue();
        assertThat(Throwables.clientFailure(new IOException(null, new IOException("Broken pipe"))))
                .isTrue();
    }

    @Test
    void otherMessagesAreNotClientFailures() {
        assertThat(Throwables.clientFailure(new IOException("Disk full"))).isFalse();
        assertThat(Throwables.clientFailure(new IllegalStateException("Broken pipe")))
                .isFalse();
    }

    @Test
    void missingMessageIsNotClientFailure() {
        assertThat(Throwables.clientFailure(new ClosedChannelException())).isFalse();
        assertThat(Throwables.clientFailure(new IllegalStateException(new ClosedChannelException())))
                .isFalse();
        assertThat(Throwables.clientFailure(new IOException(""))).isFalse();
    }
}
