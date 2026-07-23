package com.tirocinio1.tirocinio1;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class HelloApplication extends Application {
    private static final Logger LOGGER = Logger.getLogger(HelloApplication.class.getName());

    private final List<MachineController> controllers = new ArrayList<>();

    @Override
    public void start(Stage primaryStage) throws IOException {
        AppRuntime runtime = ApplicationServices.requireRuntime();
        List<MachineDefinition> machines = runtime.config().machines();

        openMachineWindow(primaryStage, machines.get(0));
        for (int i = 1; i < machines.size(); i++) {
            openMachineWindow(new Stage(), machines.get(i));
        }
    }

    private void openMachineWindow(Stage stage, MachineDefinition machine) throws IOException {
        FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource(machine.fxmlResource()));
        Scene scene = new Scene(loader.load(), 750, 530);
        MachineController controller = loader.getController();
        controllers.add(controller);

        stage.setTitle("Machine: " + machine.code());
        stage.setScene(scene);
        stage.setResizable(false);
        stage.setOnHidden(event -> controller.stopRefreshing());
        stage.show();
    }

    @Override
    public void stop() {
        controllers.forEach(MachineController::stopRefreshing);
        ApplicationServices.shutdown();
    }

    public static void main(String[] args) {
        try {
            AppRuntime runtime = buildRuntime();
            ApplicationServices.initialize(runtime);
            runtime.monitoringService().start();
            launch(args);
        } catch (ConfigurationException | SQLException e) {
            LOGGER.log(Level.SEVERE, "Application startup failed", e);
            System.exit(1);
        }
    }

    private static AppRuntime buildRuntime() throws SQLException {
        AppConfig config = AppConfig.load();
        DatabaseInitializer initializer = new DatabaseInitializer(config.database());
        initializer.initialize(config.machines());

        MachineReadingRepository repository = new JdbcMachineReadingRepository(config.database());
        ModbusMachineClient modbusClient = new JlibModbusMachineClient(
                config.modbusHost(),
                config.modbusTimeout(),
                config.modbusMapping()
        );
        MachineMonitoringService monitoringService = new MachineMonitoringService(
                config.machines(),
                modbusClient,
                repository,
                config.pollInterval(),
                config.retryPolicy()
        );
        return new AppRuntime(config, repository, monitoringService);
    }
}
