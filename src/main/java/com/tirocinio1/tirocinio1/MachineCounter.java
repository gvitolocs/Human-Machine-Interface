package com.tirocinio1.tirocinio1;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;

public final class MachineCounter {
    private long counter;
    private long partialCounter;
    private LocalDate partialCounterDate;

    public MachineCounter() {
    }

    private MachineCounter(long counter, long partialCounter, LocalDate partialCounterDate) {
        this.counter = counter;
        this.partialCounter = partialCounter;
        this.partialCounterDate = partialCounterDate;
    }

    public static MachineCounter fromLatest(MachineReading reading, ZoneId zoneId) {
        Objects.requireNonNull(reading, "reading");
        Objects.requireNonNull(zoneId, "zoneId");
        return new MachineCounter(
                reading.counter(),
                reading.partialCounter(),
                LocalDate.ofInstant(reading.timestamp(), zoneId)
        );
    }

    public synchronized MachineReading apply(MachineSample sample, Instant timestamp, ZoneId zoneId) {
        Objects.requireNonNull(sample, "sample");
        Objects.requireNonNull(timestamp, "timestamp");
        Objects.requireNonNull(zoneId, "zoneId");

        LocalDate sampleDate = LocalDate.ofInstant(timestamp, zoneId);
        if (partialCounterDate == null || !partialCounterDate.equals(sampleDate)) {
            partialCounter = 0;
            partialCounterDate = sampleDate;
        }

        if (sample.active()) {
            counter++;
            partialCounter++;
        }

        return new MachineReading(
                sample.active(),
                sample.alarm1(),
                sample.alarm2(),
                counter,
                partialCounter,
                sample.velocity(),
                sample.temperature(),
                timestamp
        );
    }
}
