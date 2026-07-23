package com.tirocinio1.tirocinio1;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Objects;
import java.util.Optional;

public final class JdbcMachineReadingRepository implements MachineReadingRepository {
    private final AppConfig.DatabaseConfig databaseConfig;

    public JdbcMachineReadingRepository(AppConfig.DatabaseConfig databaseConfig) {
        this.databaseConfig = Objects.requireNonNull(databaseConfig, "databaseConfig");
    }

    @Override
    public void save(MachineDefinition machine, MachineReading reading) throws SQLException {
        String sql = "INSERT INTO " + SqlIdentifier.quoted(machine.tableName())
                + " (state, alarm_1, alarm_2, counter, partial_counter, velocity, temperature, timestamp) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBoolean(1, reading.active());
            statement.setBoolean(2, reading.alarm1());
            statement.setBoolean(3, reading.alarm2());
            statement.setLong(4, reading.counter());
            statement.setLong(5, reading.partialCounter());
            statement.setDouble(6, reading.velocity());
            statement.setDouble(7, reading.temperature());
            statement.setTimestamp(8, Timestamp.from(reading.timestamp()));
            statement.executeUpdate();
        }
    }

    @Override
    public Optional<MachineReading> findLatest(MachineDefinition machine) throws SQLException {
        String sql = latestReadingSql(machine);
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            if (!resultSet.next()) {
                return Optional.empty();
            }
            return Optional.of(new MachineReading(
                    resultSet.getBoolean("state"),
                    resultSet.getBoolean("alarm_1"),
                    resultSet.getBoolean("alarm_2"),
                    resultSet.getLong("counter"),
                    resultSet.getLong("partial_counter"),
                    resultSet.getDouble("velocity"),
                    resultSet.getDouble("temperature"),
                    resultSet.getTimestamp("timestamp").toInstant()
            ));
        }
    }

    static String latestReadingSql(MachineDefinition machine) {
        return "SELECT state, alarm_1, alarm_2, counter, partial_counter, velocity, temperature, timestamp "
                + "FROM " + SqlIdentifier.quoted(machine.tableName())
                + " ORDER BY timestamp DESC, id DESC LIMIT 1";
    }

    private Connection connection() throws SQLException {
        return DriverManager.getConnection(databaseConfig.url(), databaseConfig.user(), databaseConfig.password());
    }
}
