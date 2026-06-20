module com.tirocinio1.tirocinio1 {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires eu.hansolo.medusa;
    requires jlibmodbus;

    opens com.tirocinio1.tirocinio1 to javafx.fxml;
    exports com.tirocinio1.tirocinio1;
}
