package com.tirocinio1.tirocinio1;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BackoffPolicyTest {
    @Test
    void growsExponentiallyAndCapsAtMaximum() {
        BackoffPolicy policy = new BackoffPolicy(Duration.ofSeconds(1), Duration.ofSeconds(5));

        assertEquals(Duration.ZERO, policy.delayAfterFailures(0));
        assertEquals(Duration.ofSeconds(1), policy.delayAfterFailures(1));
        assertEquals(Duration.ofSeconds(2), policy.delayAfterFailures(2));
        assertEquals(Duration.ofSeconds(4), policy.delayAfterFailures(3));
        assertEquals(Duration.ofSeconds(5), policy.delayAfterFailures(4));
    }

    @Test
    void rejectsMaximumSmallerThanInitialDelay() {
        assertThrows(IllegalArgumentException.class, () -> new BackoffPolicy(Duration.ofSeconds(5), Duration.ofSeconds(1)));
    }
}
