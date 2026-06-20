package com.tirocinio1.tirocinio1;

import com.intelligt.modbus.jlibmodbus.master.ModbusMaster;
import com.intelligt.modbus.jlibmodbus.master.ModbusMasterFactory;
import com.intelligt.modbus.jlibmodbus.tcp.TcpParameters;
import com.intelligt.modbus.jlibmodbus.exception.ModbusIOException;
import com.intelligt.modbus.jlibmodbus.exception.ModbusNumberException;
import com.intelligt.modbus.jlibmodbus.exception.ModbusProtocolException;

import java.net.InetAddress;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
//orario in bit, sha1 come nuovo campo tabella creato su id e i valori
public class InsertData {
    private static volatile boolean stopInserting = false;
    private static ExecutorService executor = Executors.newFixedThreadPool(3);  // Uno per ogni macchina

    public static void insertData(String url, String user, String password) {
        stopInserting = false;

        // Crea i task per le tre macchine
        Runnable taskMachine1 = createSensorTask(url, user, password, "machine_value_CS879", 1502);
        Runnable taskMachine2 = createSensorTask(url, user, password, "machine_value_CS880", 1503);
        Runnable taskMachine3 = createSensorTask(url, user, password, "machine_value_CS881", 1504);

        // Avvia i thread per ciascuna macchina
        new Thread(taskMachine1).start();
        new Thread(taskMachine2).start();
        new Thread(taskMachine3).start();
    }

    private static Runnable createSensorTask(String url, String user, String password, String tableName, int port) {
        return () -> {
            try {
                TcpParameters tcpParams = new TcpParameters();
                tcpParams.setHost(InetAddress.getByName("127.0.0.1")); // IP del server Modbus
                tcpParams.setPort(port); // Porta diversa per ciascuna macchina
                tcpParams.setKeepAlive(true);
                ModbusMaster master = ModbusMasterFactory.createModbusMasterTCP(tcpParams);
                master.setResponseTimeout(1000);
                master.connect();

                System.out.println("Connessione Modbus TCP stabilita sulla porta " + port);

                final int[] counter = {0};  // Contatore totale
                final int[] partialCounter = {0};  // Contatore parziale giornaliero
                final int[] lastResetDay = {LocalDate.now().getDayOfYear()};

                Runnable incrementCounter = () -> {
                    counter[0]++;
                    partialCounter[0]++;
                };

                while (!stopInserting) {
                    // REVIEW: This loop submits work every second to a shared fixed
                    // pool. If DB or Modbus calls take longer than one second,
                    // queued tasks can grow and insert stale readings.
                    executor.submit(() -> {
                        try (Connection conn = DriverManager.getConnection(url, user, password)) {
                            String sql = "INSERT INTO " + tableName + " (state, alarm_1, alarm_2, counter, partial_counter, velocity, temperature, timestamp) "
                                    + "VALUES (?, ?, ?, ?, ?, ?, ?, NOW())";
                            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                                int[] registerValues = master.readHoldingRegisters(1, 1, 3);
                                boolean[] coilValues = master.readCoils(1, 3, 3);

                                int state = coilValues[0] ? 1 : 0;
                                int alarm1 = coilValues[1] ? 1 : 0;
                                int alarm2 = coilValues[2] ? 1 : 0;
                                float velocity = registerValues[0] / 1000.0f;
                                float temperature = registerValues[1] / 1000.0f;

                                // Reset contatore parziale se il giorno cambia
                                int currentDay = LocalDate.now().getDayOfYear();
                                if (currentDay != lastResetDay[0]) {
                                    partialCounter[0] = 0;
                                    lastResetDay[0] = currentDay;
                                    System.out.println("❗ Il contatore parziale è stato resettato per il nuovo giorno.");
                                }

                                if (coilValues[0]) {
                                    incrementCounter.run();
                                }

                                pstmt.setInt(1, state);
                                pstmt.setInt(2, alarm1);
                                pstmt.setInt(3, alarm2);
                                pstmt.setLong(4, counter[0]);
                                pstmt.setInt(5, partialCounter[0]);
                                pstmt.setFloat(6, velocity);
                                pstmt.setFloat(7, temperature);
                                pstmt.executeUpdate();

                                System.out.println("Dati inseriti in " + tableName + " -> Stato: " + state +
                                        ", Allarme1: " + alarm1 + ", Allarme2: " + alarm2 +
                                        ", Counter Totale: " + counter[0] + ", Counter Parziale: " + partialCounter[0] +
                                        ", Velocità: " + velocity + ", Temperatura: " + temperature);
                            }
                        } catch (SQLException e) {
                            System.out.println("Errore DB: " + e.getMessage());
                        } catch (ModbusIOException | ModbusNumberException | ModbusProtocolException e) {
                            System.out.println("Errore Modbus: " + e.getMessage());
                        }
                    });

                    try {
                        Thread.sleep(1000L);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
                // REVIEW: disconnect is skipped if the loop exits through an
                // exception above. Put this in a finally block to avoid leaked
                // Modbus connections.
                master.disconnect();
            } catch (Exception e) {
                System.err.println("Errore generico: " + e.getMessage());
            }
        };
    }

    public static void stopInsertingData() {
        stopInserting = true;
        // REVIEW: After shutdown, insertData cannot be started again because the
        // static executor is never recreated.
        executor.shutdown();
    }
}
