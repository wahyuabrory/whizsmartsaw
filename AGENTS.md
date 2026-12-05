# SPK Grand Whiz

Java Swing desktop app in `com.grandwhiz.spk` for ranking hotel services using SERVQUAL, SMART weighting, and SAW. MySQL stores survey data and calculation results.

## Build, test, and package

Set `JAVA_HOME` to an installed JDK 21 or newer. Verify the JVM with `mvn -v`; `java -version` can report a different JDK from `PATH`. Use the [database-free test command](README.md#for-developers) by default.

For packaging or smoke runs, follow [Run from source](README.md#run-from-source). Startup runs Flyway against the configured MySQL database. Point smoke runs at a disposable schema.

Before a portable Windows build, check the JAR name in `scripts/build-portable-exe.ps1` against `pom.xml`. Check which database its Maven tests would use. Ask before running the script if it would delete existing files.

## Architecture and runtime boundaries

- **Service boundary and RBAC.** Route UI calls through `ServiceRegistry.getInstance()` rather than repositories. Enforce authorization in services with `AuthorizationGuard.requireAdmin()` or `requireLoggedIn()` as appropriate. `SidebarPanel` controls visibility, not authorization.
- **Panel lifecycle.** Register `AppEventBus` listeners through `BaseForm.subscribeEvent(...)` so `FormRegistry.clear()` can dispose them when navigation returns to login. Read `BaseForm`, `FormRegistry`, and `NavigationManager` in `ui/shell` for panel or navigation changes.
- **Database configuration.** For startup or connection changes, read `MainApp.main`, `AppConfig.getDbConfigPath`, and `DatabaseConfig.fromAppConfig`. The JVM property `spk.db.config` selects the properties file; `SPK_DB_*` variables can override its connection settings.

## MySQL and survey results

- **Schema changes.** Read `src/main/resources/db/migration/V1__init_mysql_schema.sql` and `repository/FlywayMigrator.java`. Leave applied migrations unchanged and use the next available Flyway version.
- **Calculations and finalization.** Read `SmartSawCalculator` for weighting and ranking, and `EvaluationService.executeCalculation` for validation, saving runs, and locking periods. Historical reports use saved calculation runs and details. Read `CalculationRepository` and `EvaluationService` before changing how results are persisted or loaded.
- **Survey imports.** Read `ImportParserService` and `ImportParserServiceTest` before changing CSV or XLSX parsing or templates. `EvaluationService.applyImportResult` rejects a preview with errors.

## Testing invariants

- **Database test isolation.** `MySqlRepositoryIntegrationTest` reads the app's database config, applies Flyway migrations, and deletes rows for its test period. Run it only against an explicitly configured disposable schema. `@TempDir` does not isolate the database.
- **Fixtures and state.** Check `V2__seed_master_data.sql` for seeded accounts and `ImportParserServiceTest` before changing the sample workbook. Reset any `SessionContext`, `AppEventBus`, or `FormRegistry` state a test uses.

## Language and UI conventions

Write all user-facing labels, `ValidationException` messages, and Javadoc comments in Indonesian. Reuse `ThemePalette`, `FlatLaf.properties`, `SvgIconUtil` for icons under `src/main/resources/icons/`, `ModalDialog` with `ModalBorder` or `MessageModal`, and `AlertUtils.getOptionAlert()` for dialogs and toasts.

## Commit messages

Follow [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/). Write subjects as `type(scope): summary`; omit the scope when it adds no context. Use `feat` for features, `fix` for bug fixes, and `docs` for documentation-only changes. Mark breaking changes with `!` before the colon or a `BREAKING CHANGE:` footer.

Example: `docs(readme): explain the first-run workflow`
