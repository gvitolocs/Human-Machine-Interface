package com.tirocinio1.tirocinio1;

import java.util.List;

public final class MachineDefinitions {
    private MachineDefinitions() {
    }

    public static List<MachineDefinition> withPorts(int cs879Port, int cs880Port, int cs881Port) {
        return List.of(
                new MachineDefinition("CS879", "machine_value_CS879", cs879Port, "tirocinio1.fxml"),
                new MachineDefinition("CS880", "machine_value_CS880", cs880Port, "tirocinio2.fxml"),
                new MachineDefinition("CS881", "machine_value_CS881", cs881Port, "tirocinio3.fxml")
        );
    }

    public static MachineDefinition requireByCode(List<MachineDefinition> machines, String code) {
        return machines.stream()
                .filter(machine -> machine.code().equals(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown machine code: " + code));
    }
}
