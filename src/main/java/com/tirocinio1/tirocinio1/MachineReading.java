package com.tirocinio1.tirocinio1;

import java.time.Instant;
import java.util.Objects;

public record MachineReading(
        boolean active,
        boolean alarm1,
        boolean alarm2,
        long counter,
        long partialCounter,
        double velocity,
        double temperature,
        Instant timestamp
) {
    public MachineReading {
        if (counter < 0) {
            throw new IllegalArgumentException("counter must not be negative");
        }
        if (partialCounter < 0) {
            throw new IllegalArgumentException("partialCounter must not be negative");
        }
        timestamp = Objects.requireNonNull(timestamp, "timestamp");
    }
}
