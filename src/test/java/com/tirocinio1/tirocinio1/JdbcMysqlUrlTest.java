package com.tirocinio1.tirocinio1;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JdbcMysqlUrlTest {
    @Test
    void parsesDatabaseAndServerUrl() {
        JdbcMysqlUrl url = JdbcMysqlUrl.parse("jdbc:mysql://localhost:3306/tirocinio_db?useSSL=false");

        assertEquals("tirocinio_db", url.databaseName());
        assertEquals("jdbc:mysql://localhost:3306/?useSSL=false", url.serverUrl());
    }

    @Test
    void rejectsUrlWithoutDatabaseName() {
        assertThrows(ConfigurationException.class, () -> JdbcMysqlUrl.parse("jdbc:mysql://localhost:3306/"));
    }

    @Test
    void rejectsUnsafeDatabaseName() {
        assertThrows(ConfigurationException.class, () -> JdbcMysqlUrl.parse("jdbc:mysql://localhost:3306/bad-name"));
    }
}
