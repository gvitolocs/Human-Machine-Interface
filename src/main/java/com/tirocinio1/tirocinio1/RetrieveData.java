package com.tirocinio1.tirocinio1;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.*;

public class RetrieveData {
    public static void retrieveData(String url, String user, String password) {
        // REVIEW: The schema creation code never creates a table named rilevazioni,
        // so this helper fails if it is called.
        String sql = "SELECT * FROM rilevazioni";

        try (Connection conn = DriverManager.getConnection(url, user, password);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                System.out.println("ID: " + rs.getString("id") +
                        ", Rilevazione: " + rs.getInt("value") +
                        ", Time: " + rs.getTimestamp("timestamp"));
            }

        } catch (SQLException e) {
            System.out.println("Errore nel recupero dei dati: " + e.getMessage());
        }
    }
}
