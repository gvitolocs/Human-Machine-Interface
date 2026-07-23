# Bug Review

This document records the technical audit results for the JavaFX/MySQL/Modbus HMI project and the fixes applied on the `codex/hmi-complete-fix` branch.

## Resolved Issues

- Hardcoded MySQL credentials were removed from Java source. Configuration now comes from environment variables or an ignored `.env` file, with placeholders in `.env.example`.
- Database initialization no longer connects directly to the application database before it exists. The initializer derives a server-level JDBC URL, creates the configured database if permitted, and then connects to the database URL.
- Startup table creation is idempotent and non-destructive. Automatic table dropping was removed.
- The three machine tables now get a latest-reading index on `(timestamp DESC, id DESC)` when missing.
- Repeated controller database code was replaced with a shared repository and shared `MachineController` base class.
- The UI no longer reads all historical rows once during `initialize()`. It refreshes the latest row periodically with a bounded query.
- Blocking database reads now run outside the JavaFX Application Thread, and UI updates are submitted with `Platform.runLater`.
- The old manual-thread plus static-executor Modbus loop was replaced by one scheduled task per machine using `scheduleWithFixedDelay`, preventing overlapping reads for the same machine and unbounded stale queues.
- Poll failures are isolated per machine. A failed machine uses bounded retry/backoff and does not stop monitoring for the other machines.
- Modbus connections are disconnected in a `finally` block after each poll attempt.
- Modbus responses are validated before reading register or coil indexes.
- Unit id, register offsets, coil offsets, scale factor, host, machine ports, timeouts, poll interval, and retry delays are configurable.
- Dead or stale helpers querying non-existent tables were removed.
- Console prints and raw stack-trace calls in application code were replaced with `java.util.logging`.
- Dynamic SQL identifiers now come from machine definitions and are validated against a safe identifier whitelist before quoting.
- Maven identifiers were renamed to `io.github.gvitolocs:human-machine-interface`.
- The invalid JavaFX module path pointing inside the JDK was removed. The JavaFX Maven plugin now uses Maven-managed JavaFX dependencies in a non-modular application setup.
- MySQL Connector/J now uses the current reverse-DNS Maven coordinate.
- Application-level unit tests were added.

## Additional Findings Beyond The Previous Review

- Medusa `21.0.7` is compiled for Java 21, while the project previously claimed Java 17 compatibility. The Maven compiler release and README now require Java 21.
- The project explicitly depended on JavaFX `23.0.1` while Medusa pulled JavaFX `21.0.4`, creating a dependency-version conflict. JavaFX is now aligned to `21.0.4`.
- The imported Maven repository declaration for the Medusa GitHub URL was unnecessary and misleading because dependencies resolve from Maven Central.
- jLibModbus does not provide a stable explicit Java module name in this dependency version. Removing `module-info.java` avoids filename-based automatic-module warnings for this application.
- The old monitor reset counters on application restart. The new monitor seeds counters from the latest database reading when possible.
- macOS/SMB AppleDouble `._*` files can appear in this checkout and can confuse Maven/Surefire. They are ignored by Git and excluded from Maven source/resource/test scanning.

## Remaining Limitations

- Real MySQL integration was not exercised by the unit tests. Run the app against a local MySQL server before relying on it operationally.
- Real Modbus TCP device compatibility was not tested. The default offsets match the imported code's assumptions, but the actual simulator or PLC register map must be verified.
- Modbus addresses are documented as zero-based protocol offsets, based on the Modbus application protocol. If a device manual uses `40001`-style labels, translate them before setting environment variables.
- The application creates missing tables and indexes but does not perform a full schema migration for legacy tables with incompatible columns.
- The counter still represents active poll samples, not a PLC-provided production counter. Read a real PLC counter register if production counts matter.
- Removing a password from the latest commit does not erase it from Git history. Rotate any exposed database credential. Do not rewrite history or force-push without explicit authorization.

## Verification So Far

- `./mvnw clean test` passes on the local checkout with Temurin 25.
- Runtime testing still requires MySQL plus three Modbus simulators or devices on the configured host and ports.
