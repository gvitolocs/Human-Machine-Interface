package com.tirocinio1.tirocinio1;

import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class MachineMonitoringService {
    private static final Logger LOGGER = Logger.getLogger(MachineMonitoringService.class.getName());

    private final List<MachineDefinition> machines;
    private final ModbusMachineClient modbusClient;
    private final MachineReadingRepository repository;
    private final Duration pollInterval;
    private final BackoffPolicy retryPolicy;
    private final Clock clock;
    private final ZoneId zoneId;
    private final ScheduledExecutorService executor;
    private final List<ScheduledFuture<?>> futures = new CopyOnWriteArrayList<>();
    private final Map<String, MachineCounter> counters = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> consecutiveFailures = new ConcurrentHashMap<>();
    private final Map<String, Instant> nextAttemptAt = new ConcurrentHashMap<>();
    private final AtomicBoolean started = new AtomicBoolean();
    private final AtomicBoolean running = new AtomicBoolean();

    public MachineMonitoringService(
            List<MachineDefinition> machines,
            ModbusMachineClient modbusClient,
            MachineReadingRepository repository,
            Duration pollInterval,
            BackoffPolicy retryPolicy
    ) {
        this(machines, modbusClient, repository, pollInterval, retryPolicy, Clock.systemDefaultZone());
    }

    MachineMonitoringService(
            List<MachineDefinition> machines,
            ModbusMachineClient modbusClient,
            MachineReadingRepository repository,
            Duration pollInterval,
            BackoffPolicy retryPolicy,
            Clock clock
    ) {
        this.machines = List.copyOf(machines);
        this.modbusClient = Objects.requireNonNull(modbusClient, "modbusClient");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.pollInterval = Objects.requireNonNull(pollInterval, "pollInterval");
        this.retryPolicy = Objects.requireNonNull(retryPolicy, "retryPolicy");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.zoneId = clock.getZone();
        this.executor = new ScheduledThreadPoolExecutor(
                Math.max(1, machines.size()),
                new DaemonThreadFactory("hmi-monitor")
        );
    }

    public void start() {
        if (!started.compareAndSet(false, true)) {
            throw new IllegalStateException("MachineMonitoringService is single-use; create a new instance to restart it");
        }
        running.set(true);
        machines.forEach(machine -> {
            seedCounter(machine);
            ScheduledFuture<?> future = executor.scheduleWithFixedDelay(
                    () -> pollMachine(machine),
                    0,
                    pollInterval.toMillis(),
                    TimeUnit.MILLISECONDS
            );
            futures.add(future);
        });
    }

    void pollMachine(MachineDefinition machine) {
        if (!running.get() || !isRetryAllowed(machine)) {
            return;
        }

        try {
            MachineSample sample = modbusClient.read(machine);
            MachineCounter counter = counters.computeIfAbsent(machine.code(), ignored -> new MachineCounter());
            MachineReading reading = counter.apply(sample, clock.instant(), zoneId);
            repository.save(machine, reading);
            consecutiveFailures.computeIfAbsent(machine.code(), ignored -> new AtomicInteger()).set(0);
            nextAttemptAt.remove(machine.code());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            running.set(false);
            LOGGER.log(Level.INFO, "Monitoring interrupted for " + machine.code(), e);
        } catch (Exception e) {
            int failures = consecutiveFailures
                    .computeIfAbsent(machine.code(), ignored -> new AtomicInteger())
                    .incrementAndGet();
            Duration delay = retryPolicy.delayAfterFailures(failures);
            nextAttemptAt.put(machine.code(), clock.instant().plus(delay));
            LOGGER.log(Level.WARNING, "Polling failed for " + machine.code() + "; retry in " + delay.toMillis() + " ms", e);
        }
    }

    void pollMachineOnceForTest(MachineDefinition machine) {
        boolean wasRunning = running.get();
        running.set(true);
        try {
            pollMachine(machine);
        } finally {
            running.set(wasRunning);
        }
    }

    public void stop() {
        running.set(false);
        futures.forEach(future -> future.cancel(true));
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            executor.shutdownNow();
        }
    }

    private void seedCounter(MachineDefinition machine) {
        try {
            repository.findLatest(machine)
                    .map(reading -> MachineCounter.fromLatest(reading, zoneId))
                    .ifPresent(counter -> counters.put(machine.code(), counter));
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Could not load previous counter state for " + machine.code(), e);
        }
    }

    private boolean isRetryAllowed(MachineDefinition machine) {
        Instant allowedAt = nextAttemptAt.get(machine.code());
        return allowedAt == null || !clock.instant().isBefore(allowedAt);
    }
}
