# spk-grandwhiz

Offline-first Java 21 Swing desktop DSS in package `com.grandwhiz.spk` for Hotel Grand Whiz Poins Simatupang using SERVQUAL, SMART weighting, SAW ranking, embedded SQLite, and Flyway. `README.md` and `PlaceholderFeaturePanel.java` carry stale "Fase 0.5" notes; treat `src/` as the complete implementation.

## Build, test, and package

Set `JAVA_HOME` to an installed JDK 21 or newer. Verify the JVM with `mvn -v`; `java -version` can report a different JDK from `PATH`. Use `mvn test` as the default check.

Use `mvn package` to build `target/spk-grandwhiz-1.0.0.jar`. For a smoke run, launch the JAR by absolute path with a JDK 21 or newer from a dedicated temporary working directory. Startup creates runtime directories and runs Flyway against the configured database. Keep the working directory and database separate from existing app data.

For a portable Windows build, read `scripts/build-portable-exe.ps1` for JDK and Maven settings. The script cleans `target/`, removes `dependency-reduced-pom.xml`, and deletes any existing `dist/SPK-GrandWhiz/` before packaging. Ask before running it if it would delete existing files.

## Architecture and runtime boundaries

- **Service boundary and RBAC.** Route UI calls through `ServiceRegistry.get()` rather than DAOs. Enforce authorization inside services via `AuthorizationGuard.requireAdmin()` or `requireAuthenticated()` against `SessionContext.getCurrentUser()`. `AppDrawerBuilder` filters menu entries by role for display only. Read `src/main/java/com/grandwhiz/spk/service/ServiceRegistry.java` and `AuthorizationGuard.java` when adding services or mutations.
- **Singleton panel lifecycle.** Main panels extend `BaseForm` and stay cached as singletons in `FormRegistry`. Register `AppEventBus` listeners through `BaseForm.subscribeEvent(...)` rather than `AppEventBus.subscribe(...)`, so `FormRegistry.clear()` unsubscribes them on login and logout. `FormRegistryAndLifecycleTest` enforces this. Read `src/main/java/com/grandwhiz/spk/ui/shell/BaseForm.java`, `FormRegistry.java`, and `NavigationManager.java` before editing navigation or panels.
- **Startup and config overrides.** `AppConfig` loads `/config/app.properties` from the classpath and overlays `./config/app.properties` when present. Read `src/main/java/com/grandwhiz/spk/app/MainApp.java` and `src/main/java/com/grandwhiz/spk/config/AppConfig.java` when changing startup or runtime directories.

## SQLite, migrations, and snapshots

Read `src/main/resources/db/migration/V1__init_schema.sql`, `src/main/java/com/grandwhiz/spk/config/DatabaseManager.java`, and `src/main/java/com/grandwhiz/spk/service/EvaluationService.java` when changing schema, DAOs, calculations, or backups.

- **Single-file SQLite.** `DatabaseManager.openConnection()` sets journal mode, foreign-key enforcement, and the busy timeout. `MigrationRunner` also sets `journal_mode = DELETE`. Keep `DELETE` mode so `-wal` and `-shm` sidecars stay absent. `BackupService` uses `VACUUM INTO` and a read-only `PRAGMA integrity_check` to validate a temporary backup before replacing the destination.
- **Soft deactivation and Flyway migrations.** `evaluation_scores` and `calculation_results` use `ON DELETE RESTRICT`. Deactivate records via `is_active` through `MasterDataService`, keeping at least 1 active criterion and 2 active alternatives, and through `UserService`, which blocks self-deactivation and removal of the last active `ADMIN`. Leave applied Flyway migrations unchanged. Use the next available version for schema changes.

## Domain couplings and pointers

- **Coupled status strings.** The calculator's exact Indonesian labels drive badge and PDF colors. Before changing a label, search for the old text in source and tests. Check renderers, UI copy, and assertions together.
- **Number formatting.** Use `NumberFormatUtil.formatScore` for 2-decimal Likert scores and raw weights, and `NumberFormatUtil.formatDecimal4` for 4-decimal normalized weights, `Rij`, and `Vi`, both with `Locale.US` and `RoundingMode.HALF_UP`.
- **PDF WinAnsi encoding.** `PdfReportService` uses OpenPDF built-in Helvetica with WinAnsi encoding. Write ASCII labels such as `"Sigma Wj"` instead of Unicode math symbols like `Σ`; `ReportAndBackupServiceTest` verifies extracted PDF text contains `"Sigma Wj"`.
- **Calculation and CSV rules.** Read `src/main/java/com/grandwhiz/spk/service/SmartSawCalculatorService.java` before changing SMART weighting, SAW normalization, or tie-breaking. Read `src/main/java/com/grandwhiz/spk/service/CsvImportService.java` before changing CSV parsing or templates.
- **Historical replay.** `EvaluationService.loadSavedCalculationOutput` recalculates from snapshotted criteria and SMART weights, stored period scores, and current alternative records selected by saved IDs. It does not display saved ranks or labels. Alternative names can change in historical reports, and code changes can affect tied ranks.

## Testing invariants

- **Test isolation.** Use `ReportAndBackupServiceTest` as the SQLite setup example: construct `DatabaseManager` with a path under `@TempDir`, then pass the manager to `MigrationRunner.migrate`. Reset any `SessionContext`, `AppEventBus`, or `FormRegistry` state the test uses.
- **Fixture contracts.** Check `V2__seed_master_data.sql` for seeded accounts. Read `ReportAndBackupServiceTest` before changing `samples/sample_survey.csv` or cold-start migration behavior.

## Language and UI conventions

Write all user-facing labels, `ValidationException` messages, and Javadoc comments in Indonesian. Reuse `ThemePalette`, `FlatLaf.properties`, `SvgIconUtil` for icons under `src/main/resources/icons/`, `ModalDialog` with `ModalBorder` or `MessageModal`, and `AlertUtils.getOptionAlert()` for dialogs and toasts.

## Commit messages

Follow [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/). Write subjects as `type(scope): summary`; omit the scope when it adds no context. Use `feat` for features, `fix` for bug fixes, and `docs` for documentation-only changes. Mark breaking changes with `!` before the colon or a `BREAKING CHANGE:` footer.

Example: `docs(readme): explain the first-run workflow`
