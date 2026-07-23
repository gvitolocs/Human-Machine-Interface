package com.tirocinio1.tirocinio1;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class AppConfig {
    static final Path DEFAULT_ENV_FILE = Path.of(".env");

    private final DatabaseConfig database;
    private final String modbusHost;
    private final List<MachineDefinition> machines;
    private final ModbusMapping modbusMapping;
    private final Duration pollInterval;
    private final Duration uiRefreshInterval;
    private final Duration modbusTimeout;
    private final BackoffPolicy retryPolicy;

    private AppConfig(
            DatabaseConfig database,
            String modbusHost,
            List<MachineDefinition> machines,
            ModbusMapping modbusMapping,
            Duration pollInterval,
            Duration uiRefreshInterval,
            Duration modbusTimeout,
            BackoffPolicy retryPolicy
    ) {
        this.database = database;
        this.modbusHost = modbusHost;
        this.machines = List.copyOf(machines);
        this.modbusMapping = modbusMapping;
        this.pollInterval = pollInterval;
        this.uiRefreshInterval = uiRefreshInterval;
        this.modbusTimeout = modbusTimeout;
        this.retryPolicy = retryPolicy;
    }

    public static AppConfig load() {
        return from(System.getenv(), DEFAULT_ENV_FILE);
    }

    static AppConfig from(Map<String, String> environment, Path localEnvFile) {
        Map<String, String> values = new LinkedHashMap<>();
        values.putAll(readEnvFileIfPresent(localEnvFile));
        environment.forEach((key, value) -> {
            if (key != null && value != null) {
                values.put(key, value);
            }
        });

        DatabaseConfig database = new DatabaseConfig(
                required(values, "HMI_DB_URL"),
                required(values, "HMI_DB_USER"),
                requiredPresent(values, "HMI_DB_PASSWORD")
        );
        JdbcMysqlUrl.parse(database.url());

        Duration pollInterval = durationMillis(values, "HMI_POLL_INTERVAL_MS", 1000, 100, 60_000);
        Duration uiRefreshInterval = durationMillis(values, "HMI_UI_REFRESH_INTERVAL_MS", pollInterval.toMillis(), 100, 60_000);
        Duration modbusTimeout = durationMillis(values, "HMI_MODBUS_TIMEOUT_MS", 1000, 100, 60_000);
        BackoffPolicy retryPolicy = new BackoffPolicy(
                durationMillis(values, "HMI_MODBUS_RETRY_INITIAL_MS", 1000, 100, 300_000),
                durationMillis(values, "HMI_MODBUS_RETRY_MAX_MS", 30_000, 100, 300_000)
        );

        String host = optional(values, "HMI_MODBUS_HOST", "127.0.0.1");
        List<MachineDefinition> machines = MachineDefinitions.withPorts(
                intValue(values, "HMI_MACHINE_1_PORT", 1502, 1, 65_535),
                intValue(values, "HMI_MACHINE_2_PORT", 1503, 1, 65_535),
                intValue(values, "HMI_MACHINE_3_PORT", 1504, 1, 65_535)
        );
        ModbusMapping mapping = new ModbusMapping(
                intValue(values, "HMI_MODBUS_UNIT_ID", 1, 1, 247),
                intValue(values, "HMI_VELOCITY_REGISTER_ADDRESS", 1, 0, 65_535),
                intValue(values, "HMI_TEMPERATURE_REGISTER_ADDRESS", 2, 0, 65_535),
                intValue(values, "HMI_STATE_COIL_ADDRESS", 3, 0, 65_535),
                intValue(values, "HMI_ALARM_1_COIL_ADDRESS", 4, 0, 65_535),
                intValue(values, "HMI_ALARM_2_COIL_ADDRESS", 5, 0, 65_535),
                doubleValue(values, "HMI_REGISTER_SCALE", 1000.0, 0.0001, 1_000_000.0)
        );

        return new AppConfig(database, host, machines, mapping, pollInterval, uiRefreshInterval, modbusTimeout, retryPolicy);
    }

    static Map<String, String> readEnvFileIfPresent(Path path) {
        if (path == null || !Files.isRegularFile(path)) {
            return Map.of();
        }
        Map<String, String> values = new LinkedHashMap<>();
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                int separator = trimmed.indexOf('=');
                if (separator <= 0) {
                    throw new ConfigurationException("Invalid .env entry at line " + lineNumber + ": expected KEY=VALUE");
                }
                String key = trimmed.substring(0, separator).trim();
                String value = trimmed.substring(separator + 1).trim();
                values.put(key, unquote(value));
            }
        } catch (IOException e) {
            throw new ConfigurationException("Unable to read local .env file: " + path, e);
        }
        return values;
    }

    private static String unquote(String value) {
        if (value.length() >= 2) {
            char first = value.charAt(0);
            char last = value.charAt(value.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                return value.substring(1, value.length() - 1);
            }
        }
        return value;
    }

    private static String required(Map<String, String> values, String key) {
        String value = requiredPresent(values, key);
        if (value.isBlank()) {
            throw new ConfigurationException(key + " must not be blank");
        }
        return value;
    }

    private static String requiredPresent(Map<String, String> values, String key) {
        if (!values.containsKey(key)) {
            throw new ConfigurationException("Missing required configuration: " + key);
        }
        return Objects.requireNonNull(values.get(key));
    }

    private static String optional(Map<String, String> values, String key, String defaultValue) {
        String value = values.get(key);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private static Duration durationMillis(Map<String, String> values, String key, long defaultValue, long min, long max) {
        return Duration.ofMillis(longValue(values, key, defaultValue, min, max));
    }

    private static int intValue(Map<String, String> values, String key, int defaultValue, int min, int max) {
        long parsed = longValue(values, key, defaultValue, min, max);
        return Math.toIntExact(parsed);
    }

    private static long longValue(Map<String, String> values, String key, long defaultValue, long min, long max) {
        String raw = values.get(key);
        long parsed;
        if (raw == null || raw.isBlank()) {
            parsed = defaultValue;
        } else {
            try {
                parsed = Long.parseLong(raw);
            } catch (NumberFormatException e) {
                throw new ConfigurationException(key + " must be a whole number", e);
            }
        }
        if (parsed < min || parsed > max) {
            throw new ConfigurationException(key + " must be between " + min + " and " + max);
        }
        return parsed;
    }

    private static double doubleValue(Map<String, String> values, String key, double defaultValue, double min, double max) {
        String raw = values.get(key);
        double parsed;
        if (raw == null || raw.isBlank()) {
            parsed = defaultValue;
        } else {
            try {
                parsed = Double.parseDouble(raw);
            } catch (NumberFormatException e) {
                throw new ConfigurationException(key + " must be a number", e);
            }
        }
        if (parsed < min || parsed > max) {
            throw new ConfigurationException(key + " must be between " + min + " and " + max);
        }
        return parsed;
    }

    public DatabaseConfig database() {
        return database;
    }

    public String modbusHost() {
        return modbusHost;
    }

    public List<MachineDefinition> machines() {
        return machines;
    }

    public ModbusMapping modbusMapping() {
        return modbusMapping;
    }

    public Duration pollInterval() {
        return pollInterval;
    }

    public Duration uiRefreshInterval() {
        return uiRefreshInterval;
    }

    public Duration modbusTimeout() {
        return modbusTimeout;
    }

    public BackoffPolicy retryPolicy() {
        return retryPolicy;
    }

    public record DatabaseConfig(String url, String user, String password) {
        public DatabaseConfig {
            Objects.requireNonNull(url, "url");
            Objects.requireNonNull(user, "user");
            Objects.requireNonNull(password, "password");
        }
    }
}
