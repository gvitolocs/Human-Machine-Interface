package com.tirocinio1.tirocinio1;

import java.sql.SQLException;
import java.util.Optional;

public interface MachineReadingRepository {
    void save(MachineDefinition machine, MachineReading reading) throws SQLException;

    Optional<MachineReading> findLatest(MachineDefinition machine) throws SQLException;
}
