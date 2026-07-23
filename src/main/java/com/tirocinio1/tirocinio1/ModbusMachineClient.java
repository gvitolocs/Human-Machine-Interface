package com.tirocinio1.tirocinio1;

public interface ModbusMachineClient {
    MachineSample read(MachineDefinition machine) throws Exception;
}
