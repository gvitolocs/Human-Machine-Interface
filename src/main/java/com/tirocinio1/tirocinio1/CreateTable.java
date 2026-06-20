package com.tirocinio1.tirocinio1;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class CreateTable {
    public static void createTable(String url, String user, String password) {
        String dropTableSQL = "DROP TABLE IF EXISTS ";

        String sql = "CREATE TABLE IF NOT EXISTS %s (" // Il %s è un segnaposto per il nome della tabella
                + "id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, "
                + "state TINYINT(1) NOT NULL DEFAULT 1, "
                + "alarm_1 TINYINT(1) NOT NULL DEFAULT 1, "
                + "alarm_2 TINYINT(1) NOT NULL DEFAULT 1, "
                + "counter BIGINT UNSIGNED NOT NULL DEFAULT 0, "
                + "partial_counter INT UNSIGNED NOT NULL DEFAULT 0, "
                + "velocity FLOAT NOT NULL, "
                + "temperature FLOAT NOT NULL, "
                + "timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP"
                + ");";

        // REVIEW: If the URL already points to tirocinio_db, the connection fails
        // before CREATE DATABASE can run when the database does not exist yet.
        // Use a server-level URL here or add createDatabaseIfNotExist=true.
        try (Connection conn = DriverManager.getConnection(url, user, password);
             Statement stmt = conn.createStatement()) {

            // Crea il database se non esiste
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS tirocinio_db;");
            System.out.println("Database 'tirocinio_db' pronto.");

            // Seleziona il database
            stmt.executeUpdate("USE tirocinio_db;");

            // Elimina le tabelle esistenti (se presenti) e crea nuove tabelle
            String[] tableNames = {"machine_value_CS879", "machine_value_CS880", "machine_value_CS881"};
            for (String tableName : tableNames) {
                // REVIEW: Dropping tables at every startup deletes the historical
                // machine measurements the HMI is supposed to display.
                // Keep this behind an explicit reset/dev-only path.
                // Elimina la tabella esistente se presente
                stmt.executeUpdate(dropTableSQL + tableName);
                System.out.println("Tabella '" + tableName + "' eliminata (se esisteva).");

                // Crea la nuova tabella per ogni nome di tabella
                stmt.executeUpdate(String.format(sql, tableName));
                System.out.println("Tabella '" + tableName + "' creata con successo.");
            }

        } catch (SQLException e) {
            System.out.println("Errore nella creazione delle tabelle: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
