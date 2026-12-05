# SPK Grand Whiz

Java Swing desktop app in `com.grandwhiz.spk` for ranking hotel services using SERVQUAL, SMART weighting, and SAW. MySQL stores survey data and calculation results.

## Build, test, and package

Set `JAVA_HOME` to an installed JDK 21 or newer. Verify the JVM with `mvn -v`; `java -version` can report a different JDK from `PATH`. Use the [database-free test command](README.md#for-developers) by default.

For packaging or smoke runs, follow [Run from source](README.md#run-from-source). Startup runs Flyway against the configured MySQL database. Point smoke runs at a disposable schema.

Before a portable Windows build, check the JAR name in `scripts/build-portable-exe.ps1` against `pom.xml`. Check which database its Maven tests would use. Ask before running the script if it would delete existing files.

## Architecture and runtime boundaries

- **Service boundary and RBAC.** Route UI calls through `ServiceRegistry.getInstance()` rather than repositories. Enforce authorization in services with `AuthorizationGuard.requireAdmin()` or `requireLoggedIn()` as appropriate. `SidebarPanel` controls visibility, not authorization.
- **Panel lifecycle.** Register `AppEventBus` listeners through `BaseForm.subscribeEvent(...)` so `FormRegistry.clear()` can dispose them when navigation returns to login. Read `BaseForm`, `FormRegistry`, and `NavigationManager` in `ui/shell` for panel or navigation changes. Reuse `ContextualPeriodBar` on panels that act on the active period.
- **Database configuration.** For startup or connection changes, read `MainApp.main`, `AppConfig.getDbConfigPath`, and `DatabaseConfig.fromAppConfig`. The JVM property `spk.db.config` selects the properties file; `SPK_DB_*` variables can override its connection settings.

## MySQL and survey results

- **Schema changes.** Read `V*__*.sql` in `src/main/resources/db/migration` and `repository/FlywayMigrator.java`. Leave applied migrations unchanged and use the next available Flyway version. Before using an older MySQL schema, check the [upgrade warning](README.md#run-from-source).
- **Criteria and weights.** Read `MasterDataService` when changing active criteria and `PeriodRepository` when changing how periods inherit default weights. Use the active criteria in their configured order for draft inputs. Keep finalized weights independent of later master-data edits.
- **Calculations and reports.** Read `SmartSawCalculator` for BENEFIT and COST normalization and ranking. Read `EvaluationService.executeCalculation`, `loadStoredOutput`, and `CalculationRepository` for finalization and saved criterion snapshots. Use stored results for historical reports. Read `PeriodComparisonPanel` for FINAL-only comparisons and `ReportExportPanel` and `PdfReportService` for PDF export.
- **Survey imports.** Read `ImportParserService` and `ImportParserServiceTest` before changing CSV or XLSX parsing or templates. Templates follow the active criteria. `EvaluationService.applyImportResult` rejects a preview with errors.

## Testing invariants

- **Database test isolation.** `MySqlRepositoryIntegrationTest` reads the app's database config, applies Flyway migrations, and deletes test periods and criteria. Run it only against an explicitly configured disposable schema. `@TempDir` does not isolate the database.
- **Fixtures and state.** Check `V2__seed_master_data.sql` for seeded accounts. Run the workbook conversion case in `ImportParserServiceTest` from a disposable source copy if the input CSV is present. It writes to `samples/`. Reset any `SessionContext`, `AppEventBus`, or `FormRegistry` state a test uses.

## Language and UI conventions

Write all user-facing labels, `ValidationException` messages, and Javadoc comments in Indonesian. Reuse `ThemePalette` and `FlatLaf.properties` for styling, `RoundedStyleUtil` for cards and badges, `SvgIconUtil` for icons, and `AlertUtils` for messages and confirmations.

## Commit messages

Follow [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/). Write subjects as `type(scope): summary`; omit the scope when it adds no context. Use `feat` for features, `fix` for bug fixes, and `docs` for documentation-only changes. Mark breaking changes with `!` before the colon or a `BREAKING CHANGE:` footer.

Example: `docs(readme): explain the first-run workflow`
