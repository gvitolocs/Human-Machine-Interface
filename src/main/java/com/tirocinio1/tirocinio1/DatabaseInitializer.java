package com.tirocinio1.tirocinio1;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class DatabaseInitializer {
    private static final Logger LOGGER = Logger.getLogger(DatabaseInitializer.class.getName());

    private final AppConfig.DatabaseConfig databaseConfig;

    public DatabaseInitializer(AppConfig.DatabaseConfig databaseConfig) {
        this.databaseConfig = Objects.requireNonNull(databaseConfig, "databaseConfig");
    }

    public void initialize(List<MachineDefinition> machines) throws SQLException {
        JdbcMysqlUrl url = JdbcMysqlUrl.parse(databaseConfig.url());
        createDatabaseIfMissing(url);
        try (Connection connection = DriverManager.getConnection(
                databaseConfig.url(),
                databaseConfig.user(),
                databaseConfig.password()
        )) {
            for (MachineDefinition machine : machines) {
                createMachineTableIfMissing(connection, machine);
                createLatestReadingIndexIfMissing(connection, machine);
            }
        }
    }

    private void createDatabaseIfMissing(JdbcMysqlUrl url) throws SQLException {
        try (Connection connection = DriverManager.getConnection(
                url.serverUrl(),
                databaseConfig.user(),
                databaseConfig.password()
        );
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE DATABASE IF NOT EXISTS " + SqlIdentifier.quoted(url.databaseName())
                    + " CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            LOGGER.info(() -> "Database is ready: " + url.databaseName());
        }
    }

    private void createMachineTableIfMissing(Connection connection, MachineDefinition machine) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(createTableSql(machine));
            LOGGER.info(() -> "Machine table is ready: " + machine.tableName());
        }
    }

    static String createTableSql(MachineDefinition machine) {
        return "CREATE TABLE IF NOT EXISTS " + SqlIdentifier.quoted(machine.tableName()) + " ("
                + "id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, "
                + "state BOOLEAN NOT NULL, "
                + "alarm_1 BOOLEAN NOT NULL, "
                + "alarm_2 BOOLEAN NOT NULL, "
                + "counter BIGINT UNSIGNED NOT NULL DEFAULT 0, "
                + "partial_counter BIGINT UNSIGNED NOT NULL DEFAULT 0, "
                + "velocity DECIMAL(10,3) NOT NULL, "
                + "temperature DECIMAL(10,3) NOT NULL, "
                + "timestamp TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)"
                + ")";
    }

    private void createLatestReadingIndexIfMissing(Connection connection, MachineDefinition machine) throws SQLException {
        String indexName = "idx_" + machine.code().toLowerCase() + "_latest";
        if (indexExists(connection, machine.tableName(), indexName)) {
            return;
        }
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE INDEX " + SqlIdentifier.quoted(indexName)
                    + " ON " + SqlIdentifier.quoted(machine.tableName()) + " (timestamp DESC, id DESC)");
            LOGGER.info(() -> "Latest-reading index is ready: " + indexName);
        } catch (SQLException e) {
            if (indexExists(connection, machine.tableName(), indexName)) {
                LOGGER.log(Level.FINE, "Index was created concurrently: " + indexName, e);
                return;
            }
            throw e;
        }
    }

    private boolean indexExists(Connection connection, String tableName, String indexName) throws SQLException {
        DatabaseMetaData metadata = connection.getMetaData();
        try (ResultSet resultSet = metadata.getIndexInfo(connection.getCatalog(), null, tableName, false, false)) {
            while (resultSet.next()) {
                if (indexName.equalsIgnoreCase(resultSet.getString("INDEX_NAME"))) {
                    return true;
                }
            }
        }
        return false;
    }
}
