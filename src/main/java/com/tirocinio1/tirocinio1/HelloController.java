package com.tirocinio1.tirocinio1;

import eu.hansolo.medusa.Gauge;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.net.URL;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class HelloController implements Initializable {

    private String[] choices = {"Registry1", "Registry2", "Registry3", "Registry4", "Registry5"};
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    private ExecutorService executor;
    private volatile boolean running = false;
    @FXML
    private Gauge gauge;
    @FXML
    private VBox vbvalue;
    @FXML
    private StackPane velsp;
    @FXML
    private Gauge gauge1;
    @FXML
    private Label tlbl;
    @FXML
    private Label vlbl;
    @FXML
    private VBox vup;
    @FXML
    private VBox vdown;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        gauge.setMinValue(0);
        gauge.setMaxValue(100);
        gauge.setValue(60);
        gauge.setUnit("°C");
        gauge.setTitle("Temperatura");
        gauge1.setMinValue(0);
        gauge1.setMaxValue(100);
        gauge1.setUnit("m/s");
        gauge1.setTitle("Velocità");
        tlbl.setText("--");
        vlbl.setText("--");
        vup.setBorder(new Border(new BorderStroke(
                Color.BLACK, BorderStrokeStyle.SOLID, new CornerRadii(5), new BorderWidths(2)
        )));
        vdown.setBorder(new Border(new BorderStroke(
                Color.BLACK, BorderStrokeStyle.SOLID, new CornerRadii(5), new BorderWidths(2)
        )));
        scheduler.scheduleAtFixedRate(this::loadDataFromDatabase, 0, 1, TimeUnit.SECONDS);

        // Impostazione delle colonne della TableView

    }

    private void loadDataFromDatabase() {
        String url = "jdbc:mysql://localhost:3306/tirocinio_db";
        String user = "root";
        String password = "1711";
        // REVIEW: No code creates a table named machine_value; the created tables
        // are machine_value_CS879, machine_value_CS880 and machine_value_CS881.
        String query = "SELECT id, velocity, temperature, timestamp FROM machine_value";

        new Thread(() -> {
            try (Connection conn = DriverManager.getConnection(url, user, password);
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {

                while (rs.next()) {
                    String value_velocity = rs.getString("velocity");
                    String value_temperature = rs.getString("temperature");
                    String timestamp = rs.getString("timestamp");
                    double doubleValue_temperature = Double.parseDouble(value_temperature);

                    double doubleValue_velocity = Double.parseDouble(value_velocity);
                    int intvalue_velocity = (int)doubleValue_velocity;
                    int intvalue_temperature = (int)doubleValue_temperature;

                    // Aggiorna la UI nel thread JavaFX
                    Platform.runLater(() -> {
                            vlbl.setText(String.valueOf(intvalue_velocity));
                            tlbl.setText(String.valueOf(intvalue_temperature));
                            // REVIEW: gauge is titled "Temperatura" and gauge1 is
                            // titled "Velocità", so these assignments are swapped.
                            gauge.setValue(doubleValue_velocity);
                            gauge1.setValue( doubleValue_temperature);

                    });
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }).start(); // Avvia il thread separato
    }


}
