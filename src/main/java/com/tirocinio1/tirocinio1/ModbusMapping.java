package com.tirocinio1.tirocinio1;

import java.util.Arrays;

public record ModbusMapping(
        int unitId,
        int velocityRegisterAddress,
        int temperatureRegisterAddress,
        int stateCoilAddress,
        int alarm1CoilAddress,
        int alarm2CoilAddress,
        double registerScale
) {
    public ModbusMapping {
        if (unitId < 1 || unitId > 247) {
            throw new IllegalArgumentException("Modbus unit id must be between 1 and 247");
        }
        requireAddress("velocityRegisterAddress", velocityRegisterAddress);
        requireAddress("temperatureRegisterAddress", temperatureRegisterAddress);
        requireAddress("stateCoilAddress", stateCoilAddress);
        requireAddress("alarm1CoilAddress", alarm1CoilAddress);
        requireAddress("alarm2CoilAddress", alarm2CoilAddress);
        if (registerScale <= 0) {
            throw new IllegalArgumentException("registerScale must be positive");
        }
    }

    public int registerStartAddress() {
        return Math.min(velocityRegisterAddress, temperatureRegisterAddress);
    }

    public int registerQuantity() {
        return Math.max(velocityRegisterAddress, temperatureRegisterAddress) - registerStartAddress() + 1;
    }

    public int coilStartAddress() {
        return Arrays.stream(new int[]{stateCoilAddress, alarm1CoilAddress, alarm2CoilAddress}).min().orElseThrow();
    }

    public int coilQuantity() {
        int max = Arrays.stream(new int[]{stateCoilAddress, alarm1CoilAddress, alarm2CoilAddress}).max().orElseThrow();
        return max - coilStartAddress() + 1;
    }

    public MachineSample toSample(int[] registerValues, boolean[] coilValues) {
        if (registerValues == null || registerValues.length < registerQuantity()) {
            throw new IllegalArgumentException("Expected at least " + registerQuantity() + " holding registers");
        }
        if (coilValues == null || coilValues.length < coilQuantity()) {
            throw new IllegalArgumentException("Expected at least " + coilQuantity() + " coils");
        }

        int registerStart = registerStartAddress();
        int coilStart = coilStartAddress();
        return new MachineSample(
                coilValues[stateCoilAddress - coilStart],
                coilValues[alarm1CoilAddress - coilStart],
                coilValues[alarm2CoilAddress - coilStart],
                registerValues[velocityRegisterAddress - registerStart] / registerScale,
                registerValues[temperatureRegisterAddress - registerStart] / registerScale
        );
    }

    private static void requireAddress(String name, int address) {
        if (address < 0 || address > 65_535) {
            throw new IllegalArgumentException(name + " must be between 0 and 65535");
        }
    }
}
