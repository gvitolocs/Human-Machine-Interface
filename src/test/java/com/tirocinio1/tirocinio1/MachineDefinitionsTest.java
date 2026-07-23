package com.tirocinio1.tirocinio1;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MachineDefinitionsTest {
    @Test
    void mapsMachinesToTablesPortsAndFxmlResources() {
        List<MachineDefinition> machines = MachineDefinitions.withPorts(1502, 1503, 1504);

        assertEquals("CS879", machines.get(0).code());
        assertEquals("machine_value_CS879", machines.get(0).tableName());
        assertEquals(1502, machines.get(0).modbusPort());
        assertEquals("tirocinio1.fxml", machines.get(0).fxmlResource());
        assertEquals("CS881", machines.get(2).code());
    }

    @Test
    void rejectsUnknownMachineCode() {
        List<MachineDefinition> machines = MachineDefinitions.withPorts(1502, 1503, 1504);

        assertThrows(IllegalArgumentException.class, () -> MachineDefinitions.requireByCode(machines, "CS999"));
    }
}
