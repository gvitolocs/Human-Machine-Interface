package com.tirocinio1.tirocinio1;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseSqlTest {
    @Test
    void tableCreationIsIdempotentAndNotDestructive() {
        String sql = DatabaseInitializer.createTableSql(new MachineDefinition("CS879", "machine_value_CS879", 1502, "tirocinio1.fxml"));

        assertTrue(sql.startsWith("CREATE TABLE IF NOT EXISTS `machine_value_CS879`"));
        assertTrue(sql.contains("PRIMARY KEY"));
        assertFalse(sql.toUpperCase().contains("DROP TABLE"));
    }

    @Test
    void latestReadingQueryUsesIndexedOrderAndLimit() {
        String sql = JdbcMachineReadingRepository.latestReadingSql(new MachineDefinition("CS879", "machine_value_CS879", 1502, "tirocinio1.fxml"));

        assertTrue(sql.contains("ORDER BY timestamp DESC, id DESC LIMIT 1"));
    }

    @Test
    void rejectsUnsafeDynamicIdentifiers() {
        assertThrows(IllegalArgumentException.class, () -> SqlIdentifier.quoted("machine_value_CS879;DROP_TABLE"));
    }
}
