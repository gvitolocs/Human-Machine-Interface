# Bug review

Analisi del progetto `Latest tirocinio/tirocinio1throwaway` importato nel repo `Human-Machine-Interface`.

## Bug e rischi principali

- `CreateTable.createTable` riceve `jdbc:mysql://localhost:3306/tirocinio_db` ma prova anche a creare `tirocinio_db`. Se il database non esiste, la connessione fallisce prima di poter eseguire `CREATE DATABASE`.
- `CreateTable.createTable` fa `DROP TABLE IF EXISTS` a ogni avvio: l'app cancella lo storico delle misurazioni prima di visualizzarlo.
- `HelloApplication` contiene password MySQL hardcoded (`root` / `1711`), quindi il progetto dipende dalla macchina locale ed espone credenziali nel repository.
- `Tirocinio1Controller`, `Tirocinio2Controller` e `Tirocinio3Controller` leggono tutte le righe una sola volta in `initialize()`. Dopo l'avvio la UI non segue i nuovi dati inseriti da `InsertData`.
- `HelloController` non sembra collegato agli FXML correnti e contiene una query su `machine_value`, tabella non creata dallo schema. Inoltre assegna velocita e temperatura ai gauge invertiti.
- `RetrieveData` legge `rilevazioni`, tabella non creata dal progetto.
- `InsertData` crea tre thread manuali che sottomettono job ogni secondo a un pool statico. Se Modbus o MySQL rallentano, la coda puo accumulare letture vecchie.
- `InsertData.stopInsertingData()` chiude l'executor statico, ma un successivo `insertData()` non lo ricrea.
- La configurazione `javafx-maven-plugin` imposta un `--module-path` verso `${java.home}/lib/javafx-packager.jar`, che non e un module path JavaFX valido.

## Verifica eseguita

- `bash ./mvnw -q test` passa nella copia estratta dallo ZIP.
- Non ci sono test applicativi: la build controlla solo la compilazione, non database, Modbus o aggiornamento UI.

## Nota sul contenuto importato

Nel file ZIP era presente anche `pyModSlave`, una build Windows con DLL/runtime PyQt. Non e stata inclusa nel commit sorgente per evitare di trasformare il repository in un dump binario; va documentata o distribuita separatamente come simulatore Modbus.
