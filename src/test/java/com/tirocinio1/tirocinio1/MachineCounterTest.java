package com.tirocinio1.tirocinio1;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MachineCounterTest {
    private static final ZoneId ZONE = ZoneId.of("UTC");

    @Test
    void incrementsOnlyWhenMachineIsActive() {
        MachineCounter counter = new MachineCounter();

        MachineReading first = counter.apply(new MachineSample(true, false, false, 1.0, 20.0), Instant.parse("2026-07-23T10:00:00Z"), ZONE);
        MachineReading second = counter.apply(new MachineSample(false, false, false, 1.0, 20.0), Instant.parse("2026-07-23T10:00:01Z"), ZONE);

        assertEquals(1, first.counter());
        assertEquals(1, first.partialCounter());
        assertEquals(1, second.counter());
        assertEquals(1, second.partialCounter());
    }

    @Test
    void resetsPartialCounterWhenDayChanges() {
        MachineCounter counter = new MachineCounter();

        counter.apply(new MachineSample(true, false, false, 1.0, 20.0), Instant.parse("2026-07-23T23:59:59Z"), ZONE);
        MachineReading nextDay = counter.apply(new MachineSample(true, false, false, 1.0, 20.0), Instant.parse("2026-07-24T00:00:00Z"), ZONE);

        assertEquals(2, nextDay.counter());
        assertEquals(1, nextDay.partialCounter());
    }

    @Test
    void resumesCountersFromLatestDatabaseReading() {
        MachineReading latest = new MachineReading(true, false, false, 42, 7, 1.0, 20.0, Instant.parse("2026-07-23T10:00:00Z"));
        MachineCounter counter = MachineCounter.fromLatest(latest, ZONE);

        MachineReading next = counter.apply(new MachineSample(true, false, false, 1.0, 20.0), Instant.parse("2026-07-23T10:00:01Z"), ZONE);

        assertEquals(43, next.counter());
        assertEquals(8, next.partialCounter());
    }
}
