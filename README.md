# Human-Machine-Interface

JavaFX human-machine interface for monitoring three machines: `CS879`, `CS880`, and `CS881`. The application reads machine state, alarms, velocity, and temperature over Modbus TCP, stores readings in MySQL, and refreshes three JavaFX/Medusa gauge windows from the latest database rows.

## Architecture

```mermaid
flowchart LR
    A["Modbus TCP devices or simulators"] --> B["JlibModbusMachineClient"]
    B --> C["MachineMonitoringService"]
    C --> D["JdbcMachineReadingRepository"]
    D --> E["MySQL machine_value_CS879/CS880/CS881"]
    E --> F["MachineController refresh tasks"]
    F --> G["JavaFX + Medusa HMI windows"]
```

Data flow:

1. `AppConfig` loads required database configuration and optional Modbus settings from environment variables or a local ignored `.env` file.
2. `DatabaseInitializer` connects to the MySQL server URL first, creates the configured database if permitted, then creates the three machine tables idempotently.
3. `MachineMonitoringService` runs one scheduled polling task per machine. A slow or failed machine does not block the others.
4. `JlibModbusMachineClient` opens a bounded Modbus TCP connection for one poll, reads configured holding registers and coils, validates response lengths, and disconnects in `finally`.
5. `JdbcMachineReadingRepository` saves readings and queries the latest row with `ORDER BY timestamp DESC, id DESC LIMIT 1`.
6. Each JavaFX controller refreshes from the repository on a background executor and updates gauges only on the JavaFX Application Thread.

## Technologies

- Java 21 source and runtime baseline.
- Maven Wrapper with Maven 3.8.5.
- JavaFX `21.0.4`.
- Medusa `21.0.7` gauges.
- jLibModbus `1.2.9.11`.
- MySQL Connector/J `8.0.33` using the current `com.mysql:mysql-connector-j` Maven coordinate.
- JUnit Jupiter `5.10.2`.

Medusa `21.0.7` is Java 21 bytecode, so the project now documents and compiles for Java 21 instead of claiming Java 17 compatibility.

## Prerequisites

- JDK 21 or newer on `PATH`.
- MySQL Server reachable from the machine running the app.
- Modbus TCP devices or simulators for the three machines.
- Network access to download Maven dependencies on the first build.

## Configuration

Create a local `.env` from `.env.example`, or export the same variables in your shell. `.env` is ignored by Git.

Required variables:

| Variable | Description |
| --- | --- |
| `HMI_DB_URL` | MySQL JDBC URL including the database name, for example `jdbc:mysql://localhost:3306/tirocinio_db?useSSL=false&serverTimezone=UTC`. |
| `HMI_DB_USER` | MySQL user for this application. |
| `HMI_DB_PASSWORD` | MySQL password for this application. May be empty only if your local MySQL account is intentionally configured that way. |

Optional variables:

| Variable | Default | Description |
| --- | --- | --- |
| `HMI_MODBUS_HOST` | `127.0.0.1` | Modbus TCP host shared by the three machine simulators/devices. |
| `HMI_MACHINE_1_PORT` | `1502` | Modbus TCP port for `CS879`. |
| `HMI_MACHINE_2_PORT` | `1503` | Modbus TCP port for `CS880`. |
| `HMI_MACHINE_3_PORT` | `1504` | Modbus TCP port for `CS881`. |
| `HMI_POLL_INTERVAL_MS` | `1000` | Delay between completed Modbus polls for each machine. |
| `HMI_UI_REFRESH_INTERVAL_MS` | `1000` | UI database refresh interval. |
| `HMI_MODBUS_TIMEOUT_MS` | `1000` | Connection and response timeout for each Modbus poll. |
| `HMI_MODBUS_RETRY_INITIAL_MS` | `1000` | First retry delay after a failed machine poll. |
| `HMI_MODBUS_RETRY_MAX_MS` | `30000` | Maximum retry delay after repeated failures. |
| `HMI_MODBUS_UNIT_ID` | `1` | Modbus unit id. |
| `HMI_VELOCITY_REGISTER_ADDRESS` | `1` | Zero-based holding-register offset for velocity. |
| `HMI_TEMPERATURE_REGISTER_ADDRESS` | `2` | Zero-based holding-register offset for temperature. |
| `HMI_STATE_COIL_ADDRESS` | `3` | Zero-based coil offset for machine state. |
| `HMI_ALARM_1_COIL_ADDRESS` | `4` | Zero-based coil offset for alarm 1. |
| `HMI_ALARM_2_COIL_ADDRESS` | `5` | Zero-based coil offset for alarm 2. |
| `HMI_REGISTER_SCALE` | `1000` | Divisor applied to raw register values. |

Modbus addresses here are protocol offsets. They are not `40001`/`00001` label numbers from device manuals.

## Database Setup

The application can create the database if `HMI_DB_USER` has `CREATE` privileges on the MySQL server. If you prefer least privilege, create the database and grant only that schema before running:

```sql
CREATE DATABASE IF NOT EXISTS tirocinio_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'hmi_user'@'localhost' IDENTIFIED BY '<choose-a-strong-password>';
GRANT SELECT, INSERT, CREATE, INDEX ON tirocinio_db.* TO 'hmi_user'@'localhost';
FLUSH PRIVILEGES;
```

Tables are created idempotently:

- `machine_value_CS879`
- `machine_value_CS880`
- `machine_value_CS881`

Startup never deletes historical readings. No destructive reset is provided by the application.

## Modbus Setup

For local simulator testing, run three Modbus TCP simulators on the configured host:

- `CS879`: port `1502`
- `CS880`: port `1503`
- `CS881`: port `1504`

The default mapping expects:

- holding register offset `1`: velocity scaled by `HMI_REGISTER_SCALE`
- holding register offset `2`: temperature scaled by `HMI_REGISTER_SCALE`
- coil offset `3`: state
- coil offset `4`: alarm 1
- coil offset `5`: alarm 2

The repository includes a small no-dependency demo responder for local UI/database checks:

```bash
python3 tools/modbus_responder.py
```

By default it listens on `127.0.0.1:1502`, `127.0.0.1:1503`, and `127.0.0.1:1504`, sets each machine state coil to running, leaves both alarm coils off, and returns moving velocity/temperature values using the default register mapping above.

When launching the JavaFX app on a Mac from an SMB-mounted `nespc` folder, `127.0.0.1` means the Mac. Run the responder on the Mac, or run an equivalent responder/device on `nespc` and set `HMI_MODBUS_HOST=192.168.178.45`.

Device compatibility must be confirmed against the real device or simulator register map.

## Build, Test, And Run

Compile and run unit tests:

```bash
./mvnw clean test
```

Run the full Maven verification lifecycle:

```bash
./mvnw verify
```

Run the JavaFX application after configuring `.env` or shell variables:

```bash
./mvnw javafx:run
```

Close all HMI windows, or interrupt the Maven process, to stop the application. `Application.stop()` shuts down UI refresh tasks and the monitoring scheduler; each Modbus poll closes its TCP connection after the read attempt.

## Security Notes

- Real credentials belong only in environment variables or local ignored files such as `.env`.
- `.env.example` contains placeholders only.
- Removing credentials from the latest source commit does not remove any previously committed secret from Git history. Rotate any exposed database password and avoid history rewriting unless explicitly planned.
- The app validates database, table, and index identifiers before building SQL strings.
- Modbus TCP has no built-in transport security in this project. Use a trusted network or add a secured gateway if this is deployed outside a local lab.

## Current Limitations

- Unit tests cover configuration, SQL string safety, Modbus value mapping, counter behavior, retry/backoff behavior, and scheduler error isolation. They do not prove compatibility with real industrial hardware.
- MySQL schema creation and repository SQL are implemented for MySQL, but the automated tests do not start a MySQL instance.
- The counter currently counts active samples, preserving the behavior of the imported project. If a physical production counter exists in the PLC, prefer reading that register directly.
- Existing databases created by the old version are not destructively migrated. If an old table is missing columns or indexes, inspect and migrate it manually.
