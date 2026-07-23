package com.tirocinio1.tirocinio1;

public record AppRuntime(
        AppConfig config,
        MachineReadingRepository repository,
        MachineMonitoringService monitoringService
) implements AutoCloseable {
    @Override
    public void close() {
        monitoringService.stop();
    }
}
