package com.tirocinio1.tirocinio1;

import java.util.Objects;

public record MachineDefinition(String code, String tableName, int modbusPort, String fxmlResource) {
    public MachineDefinition {
        code = Objects.requireNonNull(code, "code");
        tableName = SqlIdentifier.requireSafe(Objects.requireNonNull(tableName, "tableName"));
        fxmlResource = Objects.requireNonNull(fxmlResource, "fxmlResource");
        if (code.isBlank()) {
            throw new IllegalArgumentException("Machine code must not be blank");
        }
        if (modbusPort < 1 || modbusPort > 65_535) {
            throw new IllegalArgumentException("Invalid Modbus TCP port: " + modbusPort);
        }
    }
}
