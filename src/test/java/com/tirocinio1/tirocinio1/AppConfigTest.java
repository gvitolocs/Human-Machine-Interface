package com.tirocinio1.tirocinio1;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AppConfigTest {
    @TempDir
    Path tempDir;

    @Test
    void loadsRequiredDatabaseValuesAndDefaults() {
        AppConfig config = AppConfig.from(requiredEnvironment(), tempDir.resolve("missing.env"));

        assertEquals("jdbc:mysql://localhost:3306/tirocinio_db", config.database().url());
        assertEquals("hmi_user", config.database().user());
        assertEquals("<placeholder>", config.database().password());
        assertEquals("127.0.0.1", config.modbusHost());
        assertEquals(Duration.ofMillis(1000), config.pollInterval());
        assertEquals(1502, config.machines().get(0).modbusPort());
        assertEquals("machine_value_CS879", config.machines().get(0).tableName());
    }

    @Test
    void environmentOverridesLocalEnvFile() throws IOException {
        Path localEnv = tempDir.resolve(".env");
        Files.writeString(localEnv, """
                HMI_DB_URL=jdbc:mysql://localhost:3306/file_db
                HMI_DB_USER=file_user
                HMI_DB_PASSWORD=<file-placeholder>
                HMI_MODBUS_HOST=192.0.2.10
                HMI_MACHINE_1_PORT=2502
                """);

        Map<String, String> env = requiredEnvironment();
        env.put("HMI_MODBUS_HOST", "192.0.2.20");
        AppConfig config = AppConfig.from(env, localEnv);

        assertEquals("jdbc:mysql://localhost:3306/tirocinio_db", config.database().url());
        assertEquals("192.0.2.20", config.modbusHost());
        assertEquals(2502, config.machines().get(0).modbusPort());
    }

    @Test
    void stripsQuotesInLocalEnvFile() throws IOException {
        Path localEnv = tempDir.resolve(".env");
        Files.writeString(localEnv, """
                HMI_DB_URL="jdbc:mysql://localhost:3306/local_db?useSSL=false&serverTimezone=UTC"
                HMI_DB_USER='local_user'
                HMI_DB_PASSWORD='<local-placeholder>'
                """);

        AppConfig config = AppConfig.from(Map.of(), localEnv);

        assertEquals("jdbc:mysql://localhost:3306/local_db?useSSL=false&serverTimezone=UTC", config.database().url());
        assertEquals("local_user", config.database().user());
        assertEquals("<local-placeholder>", config.database().password());
    }

    @Test
    void rejectsMissingDatabasePasswordEvenIfOtherDefaultsExist() {
        Map<String, String> env = requiredEnvironment();
        env.remove("HMI_DB_PASSWORD");

        assertThrows(ConfigurationException.class, () -> AppConfig.from(env, tempDir.resolve("missing.env")));
    }

    @Test
    void rejectsInvalidPollInterval() {
        Map<String, String> env = requiredEnvironment();
        env.put("HMI_POLL_INTERVAL_MS", "1");

        assertThrows(ConfigurationException.class, () -> AppConfig.from(env, tempDir.resolve("missing.env")));
    }

    private Map<String, String> requiredEnvironment() {
        Map<String, String> env = new HashMap<>();
        env.put("HMI_DB_URL", "jdbc:mysql://localhost:3306/tirocinio_db");
        env.put("HMI_DB_USER", "hmi_user");
        env.put("HMI_DB_PASSWORD", "<placeholder>");
        return env;
    }
}
