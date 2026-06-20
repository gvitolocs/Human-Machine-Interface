package com.tirocinio1.tirocinio1;

import eu.hansolo.medusa.Gauge;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.application.Platform;
import javafx.scene.layout.VBox;
import javafx.scene.layout.StackPane;
import java.sql.*;

public class Tirocinio1Controller {

    @FXML
    private VBox vup;
    @FXML
    private Gauge gauge;  // Velocità
    @FXML
    private VBox vbvalue;
    @FXML
    private StackPane velsp;
    @FXML
    private Label tlbl;  // Etichetta temperatura
    @FXML
    private VBox vdown;
    @FXML
    private Label vlbl;  // Etichetta velocità
    @FXML
    private Gauge gauge1;  // Temperatura

    // Metodo di inizializzazione
    public void initialize() {
        // Inizializza la finestra con i dati della macchina CS879
        loadMachineData();
    }

    // Metodo per caricare i dati dalla tabella 'machine_value_CS879'
    private void loadMachineData() {
        String url = "jdbc:mysql://localhost:3306/tirocinio_db";
        String user = "root";
        String password = "1711";
        // REVIEW: This reads every historical row once during initialize(). The UI
        // will not keep updating while InsertData adds new values; query the latest
        // row with ORDER BY timestamp DESC LIMIT 1 on a scheduled refresh instead.
        String query = "SELECT velocity, temperature FROM machine_value_CS879";

        new Thread(() -> {
            try (Connection conn = DriverManager.getConnection(url, user, password);
                 PreparedStatement stmt = conn.prepareStatement(query)) {

                ResultSet rs = stmt.executeQuery();

                while (rs.next()) {
                    double temperature = rs.getDouble("temperature");
                    double velocity = rs.getDouble("velocity");

                    // Aggiorna la UI nel thread JavaFX
                    Platform.runLater(() -> {
                        // Imposta i valori sulle etichette
                        tlbl.setText(String.valueOf((int)temperature));
                        vlbl.setText(String.valueOf((int)velocity) );

                        // Imposta i valori sui gauge
                        gauge1.setValue(temperature);
                        gauge.setValue(velocity);
                    });
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }).start(); // Esegui il caricamento dei dati in un thread separato
    }
}
