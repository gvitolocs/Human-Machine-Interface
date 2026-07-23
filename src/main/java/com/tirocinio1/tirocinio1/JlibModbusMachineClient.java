package com.tirocinio1.tirocinio1;

import com.intelligt.modbus.jlibmodbus.exception.ModbusIOException;
import com.intelligt.modbus.jlibmodbus.master.ModbusMaster;
import com.intelligt.modbus.jlibmodbus.master.ModbusMasterFactory;
import com.intelligt.modbus.jlibmodbus.tcp.TcpParameters;

import java.net.InetAddress;
import java.time.Duration;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class JlibModbusMachineClient implements ModbusMachineClient {
    private static final Logger LOGGER = Logger.getLogger(JlibModbusMachineClient.class.getName());

    private final String host;
    private final Duration timeout;
    private final ModbusMapping mapping;

    public JlibModbusMachineClient(String host, Duration timeout, ModbusMapping mapping) {
        this.host = Objects.requireNonNull(host, "host");
        this.timeout = Objects.requireNonNull(timeout, "timeout");
        this.mapping = Objects.requireNonNull(mapping, "mapping");
    }

    @Override
    public MachineSample read(MachineDefinition machine) throws Exception {
        TcpParameters parameters = new TcpParameters();
        parameters.setHost(InetAddress.getByName(host));
        parameters.setPort(machine.modbusPort());
        parameters.setKeepAlive(false);
        parameters.setConnectionTimeout(Math.toIntExact(timeout.toMillis()));

        ModbusMaster master = ModbusMasterFactory.createModbusMasterTCP(parameters);
        master.setResponseTimeout(Math.toIntExact(timeout.toMillis()));

        try {
            master.connect();
            int[] registers = master.readHoldingRegisters(
                    mapping.unitId(),
                    mapping.registerStartAddress(),
                    mapping.registerQuantity()
            );
            boolean[] coils = master.readCoils(
                    mapping.unitId(),
                    mapping.coilStartAddress(),
                    mapping.coilQuantity()
            );
            return mapping.toSample(registers, coils);
        } finally {
            disconnect(master, machine);
        }
    }

    private void disconnect(ModbusMaster master, MachineDefinition machine) {
        if (!master.isConnected()) {
            return;
        }
        try {
            master.disconnect();
        } catch (ModbusIOException e) {
            LOGGER.log(Level.WARNING, "Could not disconnect Modbus client for " + machine.code(), e);
        }
    }
}
