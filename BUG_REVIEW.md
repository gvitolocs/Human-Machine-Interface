# Bug review

Analysis of the `Latest tirocinio/tirocinio1throwaway` project imported into the `Human-Machine-Interface` repository.

## Main bugs and risks

- `CreateTable.createTable` receives `jdbc:mysql://localhost:3306/tirocinio_db`, but it also tries to create `tirocinio_db`. If the database does not already exist, the connection fails before `CREATE DATABASE` can run.
- `CreateTable.createTable` runs `DROP TABLE IF EXISTS` on every startup: the application deletes historical measurements before displaying them.
- `HelloApplication` contains hardcoded MySQL credentials (`root` / `1711`), so the project depends on one local machine and exposes credentials in the repository.
- `Tirocinio1Controller`, `Tirocinio2Controller`, and `Tirocinio3Controller` read all rows only once in `initialize()`. After startup, the UI does not follow new records inserted by `InsertData`.
- `HelloController` does not appear to be connected to the current FXML files and contains a query against `machine_value`, a table that is not created by the schema. It also assigns speed and temperature to the wrong gauges.
- `RetrieveData` reads from `rilevazioni`, a table that is not created by the project.
- `InsertData` creates three manual threads that submit jobs every second to a static executor pool. If Modbus or MySQL slows down, the queue can accumulate stale reads.
- `InsertData.stopInsertingData()` shuts down the static executor, but a later `insertData()` call does not recreate it.
- The `javafx-maven-plugin` configuration sets a `--module-path` pointing to `${java.home}/lib/javafx-packager.jar`, which is not a valid JavaFX module path.

## Verification performed

- `bash ./mvnw -q test` passes in the copy extracted from the ZIP archive.
- There are no application-level tests: the build only checks compilation, not the database, Modbus, or UI refresh behavior.

## Note on imported content

The ZIP file also included `pyModSlave`, a Windows build with DLL/PyQt runtime files. It was not included in the source commit to avoid turning the repository into a binary dump; it should be documented or distributed separately as a Modbus simulator.
