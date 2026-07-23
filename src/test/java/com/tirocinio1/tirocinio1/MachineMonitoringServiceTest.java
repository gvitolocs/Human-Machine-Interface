package com.tirocinio1.tirocinio1;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MachineMonitoringServiceTest {
    private static final MachineDefinition CS879 = new MachineDefinition("CS879", "machine_value_CS879", 1502, "tirocinio1.fxml");
    private static final MachineDefinition CS880 = new MachineDefinition("CS880", "machine_value_CS880", 1503, "tirocinio2.fxml");
    private static final Logger SERVICE_LOGGER = Logger.getLogger(MachineMonitoringService.class.getName());
    private static Level previousLogLevel;

    @BeforeAll
    static void silenceExpectedFailureLogs() {
        previousLogLevel = SERVICE_LOGGER.getLevel();
        SERVICE_LOGGER.setLevel(Level.OFF);
    }

    @AfterAll
    static void restoreLogging() {
        SERVICE_LOGGER.setLevel(previousLogLevel);
    }

    @Test
    void pollSavesReadingWithCounter() {
        MutableClock clock = new MutableClock(Instant.parse("2026-07-23T10:00:00Z"));
        FakeRepository repository = new FakeRepository();
        FakeModbusClient modbus = new FakeModbusClient(Map.of(CS879.code(), new MachineSample(true, false, false, 3.5, 72.0)));
        MachineMonitoringService service = service(List.of(CS879), modbus, repository, clock);

        service.pollMachineOnceForTest(CS879);

        assertEquals(1, repository.saved.get(CS879.code()).size());
        MachineReading reading = repository.saved.get(CS879.code()).get(0);
        assertEquals(1, reading.counter());
        assertEquals(1, reading.partialCounter());
        assertEquals(3.5, reading.velocity());
    }

    @Test
    void failedMachineBacksOffWithoutPollingAgainTooSoon() {
        MutableClock clock = new MutableClock(Instant.parse("2026-07-23T10:00:00Z"));
        FakeRepository repository = new FakeRepository();
        FakeModbusClient modbus = new FakeModbusClient(Map.of());
        modbus.failures.put(CS879.code(), new IllegalStateException("offline"));
        MachineMonitoringService service = service(List.of(CS879), modbus, repository, clock);

        service.pollMachineOnceForTest(CS879);
        service.pollMachineOnceForTest(CS879);
        clock.advance(Duration.ofSeconds(1));
        service.pollMachineOnceForTest(CS879);

        assertEquals(2, modbus.readCount.get());
        assertEquals(0, repository.saved.getOrDefault(CS879.code(), List.of()).size());
    }

    @Test
    void oneMachineFailureDoesNotStopAnotherMachine() {
        MutableClock clock = new MutableClock(Instant.parse("2026-07-23T10:00:00Z"));
        FakeRepository repository = new FakeRepository();
        FakeModbusClient modbus = new FakeModbusClient(Map.of(CS880.code(), new MachineSample(true, false, false, 4.0, 70.0)));
        modbus.failures.put(CS879.code(), new IllegalStateException("offline"));
        MachineMonitoringService service = service(List.of(CS879, CS880), modbus, repository, clock);

        service.pollMachineOnceForTest(CS879);
        service.pollMachineOnceForTest(CS880);

        assertEquals(1, repository.saved.get(CS880.code()).size());
    }

    @Test
    void serviceIsExplicitlySingleUse() {
        MutableClock clock = new MutableClock(Instant.parse("2026-07-23T10:00:00Z"));
        FakeRepository repository = new FakeRepository();
        FakeModbusClient modbus = new FakeModbusClient(Map.of(CS879.code(), new MachineSample(false, false, false, 0, 0)));
        MachineMonitoringService service = service(List.of(CS879), modbus, repository, clock);

        service.start();
        service.stop();

        assertThrows(IllegalStateException.class, service::start);
    }

    private MachineMonitoringService service(
            List<MachineDefinition> machines,
            ModbusMachineClient modbus,
            MachineReadingRepository repository,
            Clock clock
    ) {
        return new MachineMonitoringService(
                machines,
                modbus,
                repository,
                Duration.ofHours(1),
                new BackoffPolicy(Duration.ofSeconds(1), Duration.ofSeconds(5)),
                clock
        );
    }

    private static final class FakeModbusClient implements ModbusMachineClient {
        private final Map<String, MachineSample> samples;
        private final Map<String, Exception> failures = new ConcurrentHashMap<>();
        private final AtomicInteger readCount = new AtomicInteger();

        private FakeModbusClient(Map<String, MachineSample> samples) {
            this.samples = samples;
        }

        @Override
        public MachineSample read(MachineDefinition machine) throws Exception {
            readCount.incrementAndGet();
            Exception failure = failures.get(machine.code());
            if (failure != null) {
                throw failure;
            }
            return samples.get(machine.code());
        }
    }

    private static final class FakeRepository implements MachineReadingRepository {
        private final Map<String, List<MachineReading>> saved = new ConcurrentHashMap<>();

        @Override
        public void save(MachineDefinition machine, MachineReading reading) {
            saved.computeIfAbsent(machine.code(), ignored -> new ArrayList<>()).add(reading);
        }

        @Override
        public Optional<MachineReading> findLatest(MachineDefinition machine) throws SQLException {
            List<MachineReading> readings = saved.get(machine.code());
            if (readings == null || readings.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(readings.get(readings.size() - 1));
        }
    }

    private static final class MutableClock extends Clock {
        private Instant instant;

        private MutableClock(Instant instant) {
            this.instant = instant;
        }

        private void advance(Duration duration) {
            instant = instant.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(instant, zone);
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
