package com.tirocinio1.tirocinio1;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class HelloApplication extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        // Finestra per la macchina CS879
        FXMLLoader loader1 = new FXMLLoader(getClass().getResource("tirocinio1.fxml"));
        Scene scene1 = new Scene(loader1.load(), 750, 530);
        Stage stage1 = new Stage();
        stage1.setTitle("Machine: CS879");
        stage1.setScene(scene1);
        stage1.setResizable(false);
        stage1.show();

        // Finestra per la macchina CS880
        FXMLLoader loader2 = new FXMLLoader(getClass().getResource("tirocinio2.fxml"));
        Scene scene2 = new Scene(loader2.load(), 750, 530);
        Stage stage2 = new Stage();
        stage2.setTitle("Machine: CS880");
        stage2.setScene(scene2);
        stage2.setResizable(false);
        stage2.show();

        // Finestra per la macchina CS881
        FXMLLoader loader3 = new FXMLLoader(getClass().getResource("tirocinio3.fxml"));
        Scene scene3 = new Scene(loader3.load(), 750, 530);
        Stage stage3 = new Stage();
        stage3.setTitle("Machine: CS881");
        stage3.setScene(scene3);
        stage3.setResizable(false);
        stage3.show();
    }

    public static void main(String[] args) {
        // Parametri MySQL
        // REVIEW: Hardcoded credentials make the app machine-specific and expose a
        // password in Git. Prefer environment variables or a local ignored config.
        String url = "jdbc:mysql://localhost:3306/tirocinio_db";
        String user = "root";
        String password = "1711";

        // 1. Creare la tabella
        CreateTable.createTable(url, user, password);

        // 2. Inserire i dati
        InsertData.insertData(url, user, password);

        // Avvia l'applicazione JavaFX
        launch();
    }
}
