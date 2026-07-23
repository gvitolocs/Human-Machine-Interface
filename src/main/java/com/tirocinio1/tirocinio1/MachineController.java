package com.tirocinio1.tirocinio1;

import eu.hansolo.medusa.Gauge;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

import java.sql.SQLException;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import java.util.logging.Logger;

public abstract class MachineController {
    private static final Logger LOGGER = Logger.getLogger(MachineController.class.getName());

    private final String machineCode;
    private final AtomicBoolean refreshing = new AtomicBoolean();
    private final AtomicLong refreshVersion = new AtomicLong();
    private ScheduledExecutorService refreshExecutor;
    private MachineDefinition machine;
    private MachineReadingRepository repository;

    @FXML
    protected Gauge gauge;
    @FXML
    protected Label tlbl;
    @FXML
    protected Label vlbl;
    @FXML
    protected Gauge gauge1;

    protected MachineController(String machineCode) {
        this.machineCode = machineCode;
    }

    @FXML
    public void initialize() {
        AppRuntime runtime = ApplicationServices.requireRuntime();
        machine = MachineDefinitions.requireByCode(runtime.config().machines(), machineCode);
        repository = runtime.repository();
        tlbl.setText("--");
        vlbl.setText("--");

        refreshExecutor = Executors.newSingleThreadScheduledExecutor(
                new DaemonThreadFactory("hmi-ui-refresh-" + machine.code())
        );
        refreshing.set(true);
        refreshExecutor.scheduleWithFixedDelay(
                this::loadLatestReading,
                0,
                runtime.config().uiRefreshInterval().toMillis(),
                TimeUnit.MILLISECONDS
        );
    }

    public void stopRefreshing() {
        refreshing.set(false);
        refreshVersion.incrementAndGet();
        if (refreshExecutor != null) {
            refreshExecutor.shutdownNow();
        }
    }

    private void loadLatestReading() {
        if (!refreshing.get()) {
            return;
        }
        long version = refreshVersion.incrementAndGet();
        try {
            Optional<MachineReading> reading = repository.findLatest(machine);
            Platform.runLater(() -> {
                if (refreshing.get() && version == refreshVersion.get()) {
                    reading.ifPresentOrElse(this::renderReading, this::renderNoReading);
                }
            });
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Could not refresh latest reading for " + machine.code(), e);
        }
    }

    private void renderReading(MachineReading reading) {
        tlbl.setText(formatValue(reading.temperature()));
        vlbl.setText(formatValue(reading.velocity()));
        gauge1.setValue(reading.temperature());
        gauge.setValue(reading.velocity());
    }

    private void renderNoReading() {
        tlbl.setText("--");
        vlbl.setText("--");
        gauge1.setValue(0);
        gauge.setValue(0);
    }

    private String formatValue(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
