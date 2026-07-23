package com.tirocinio1.tirocinio1;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModbusMappingTest {
    @Test
    void calculatesContiguousRegisterAndCoilWindows() {
        ModbusMapping mapping = new ModbusMapping(1, 3, 1, 8, 6, 7, 1000);

        assertEquals(1, mapping.registerStartAddress());
        assertEquals(3, mapping.registerQuantity());
        assertEquals(6, mapping.coilStartAddress());
        assertEquals(3, mapping.coilQuantity());
    }

    @Test
    void convertsModbusValuesToSampleUsingConfiguredOffsets() {
        ModbusMapping mapping = new ModbusMapping(1, 3, 1, 8, 6, 7, 1000);

        MachineSample sample = mapping.toSample(
                new int[]{72500, 0, 3100},
                new boolean[]{true, false, true}
        );

        assertTrue(sample.active());
        assertTrue(sample.alarm1());
        assertFalse(sample.alarm2());
        assertEquals(3.1, sample.velocity());
        assertEquals(72.5, sample.temperature());
    }

    @Test
    void rejectsShortRegisterResponse() {
        ModbusMapping mapping = new ModbusMapping(1, 1, 2, 3, 4, 5, 1000);

        assertThrows(IllegalArgumentException.class, () -> mapping.toSample(new int[]{100}, new boolean[]{true, false, false}));
    }

    @Test
    void rejectsShortCoilResponse() {
        ModbusMapping mapping = new ModbusMapping(1, 1, 2, 3, 4, 5, 1000);

        assertThrows(IllegalArgumentException.class, () -> mapping.toSample(new int[]{100, 200}, new boolean[]{true}));
    }
}
