package com.tirocinio1.tirocinio1;

import java.time.Duration;
import java.util.Objects;

public record BackoffPolicy(Duration initialDelay, Duration maxDelay) {
    public BackoffPolicy {
        initialDelay = Objects.requireNonNull(initialDelay, "initialDelay");
        maxDelay = Objects.requireNonNull(maxDelay, "maxDelay");
        if (initialDelay.isNegative() || initialDelay.isZero()) {
            throw new IllegalArgumentException("initialDelay must be positive");
        }
        if (maxDelay.compareTo(initialDelay) < 0) {
            throw new IllegalArgumentException("maxDelay must be greater than or equal to initialDelay");
        }
    }

    public Duration delayAfterFailures(int consecutiveFailures) {
        if (consecutiveFailures <= 0) {
            return Duration.ZERO;
        }
        long multiplier = 1L << Math.min(consecutiveFailures - 1, 30);
        Duration candidate = safeMultiply(initialDelay, multiplier);
        return candidate.compareTo(maxDelay) > 0 ? maxDelay : candidate;
    }

    private static Duration safeMultiply(Duration duration, long multiplier) {
        try {
            return duration.multipliedBy(multiplier);
        } catch (ArithmeticException e) {
            return Duration.ofMillis(Long.MAX_VALUE);
        }
    }
}
