# Human-Machine-Interface

JavaFX HMI for three machines (`CS879`, `CS880`, `CS881`) backed by MySQL and Modbus TCP sensor reads.

## Project contents

- Maven JavaFX application in `src/main/java`.
- FXML layouts in `src/main/resources`.
- Inline `// REVIEW:` comments marking the most important bug risks found during review.
- `BUG_REVIEW.md` with a compact review summary.

## Build check

```bash
bash ./mvnw -q test
```

The current project compiles, but runtime testing still requires a local MySQL server and Modbus simulators on ports `1502`, `1503`, and `1504`.
