# AGENTS.md

Java 11 Swing desktop DSS for evaluating hotel service quality using SAW and SMART (`com.spk.main.Main`). NetBeans Ant project; all UI is hand-coded Swing (MigLayout, FlatLaf, `raven.modal`) with no `.form` files.

## Build and run

- Source and target level is Java 11 (`nbproject/project.properties`). Read `lib/nblibraries.properties` when resolving or adding bundled JARs.
- Keep `lib/Modal_Dialog/modal-dialog-demo-2.1.0.jar` on the classpath because `Main` and `MainForm` import `DemoPreferences` and demo icons from it at runtime.
- Pass `-Dlibraries.path=lib/nblibraries.properties` when running `ant` on Linux (`nbproject/project.xml` and `nbproject/build-impl.xml` store Windows backslashes).
- Override `run.jvmargs` on JDK 17+ (`-Drun.jvmargs=`), because `nbproject/project.properties` sets `--illegal-access=deny`, which JDK 17 removed.
- Run from the repository root with `build/classes`, `resources`, `src`, and all JARs under `lib/*/` on `-cp`:
  - `AppConfig` loads `config.properties` from the classpath.
  - `Main` loads `resources/fonts/Poppins-Regular.ttf` from disk relative to CWD.
  - `ReportDAO` loads `src/com/spk/report/<name>.jasper` from disk relative to CWD.
  - FlatLaf themes and SVG/PNG icons load from `src/com/spk/` resources.

## Architecture and wiring

- Startup flows from `Main` to `FormManager.install`, `FormAuth` (`FormLogin`/`FormRegister`), `FormManager.login`, and `MainForm` with the `Menu` drawer.
- To add a top-level screen, extend `com.spk.main.Form` with a public no-arg constructor (`AllForms.getForm` instantiates and caches one instance per class), override `formOpen()` to refresh dynamic state, and register it in `src/com/spk/main/Menu.java`.
- `Menu.java` is the sole RBAC boundary (`ADMIN` gets `adminMenu`; `USER` gets `userMenu`, which still exposes `FormUser`). Enforce role checks explicitly when adding restricted actions.
- `src/com/spk/form/input/` mixes two patterns. `FormInputAlternatif`, `FormInputKriteria`, `FormInputSubKriteria`, and `FormInputUser` are `JPanel`s opened inside `ModalDialog` (`"form input"` / `"form update"`), while `FormInputNilai`, `FormUserProfile`, and `FormChangePassword` are full `Form` pages.
- To add an entity, update both SQL dumps, then add matching classes under `model/`, `service/`, `dao/`, and `tablemodel/`.

## Database and auth

- Read `resources/config.properties` for MySQL connection defaults and `db_spk_saw_smart_hotel.sql` for schema, cascades, and seed data. Keep `docs/db_spk_saw_smart_hotel (Structure Only).sql` in sync on every schema change.
- `DatabaseConnection.getConnection()` caches one static `Connection` without reconnect checks and calls `System.exit(0)` on `SQLException`. Existing DAOs swallow `SQLException` via `e.printStackTrace()` and omit `.close()` in several methods; use try-with-resources and surface errors in new or modified DAO code.
- Passwords use BCrypt (`jbcrypt`). `FormLogin` disables public sign-up (`FormRegister`) whenever `user` contains any row; non-BCrypt DB values throw `IllegalArgumentException` in `BCrypt.checkpw`.
- `FormManager.logout()` leaves `loggedInUser` populated until the next login.

## SAW and SMART calculations

- All calculation logic lives in the Swing forms (`FormHasilSAW`, `FormHasilSMART`, `FormPerhitunganSAW`, `FormPerhitunganSMART`), not in `service/` or `dao/`.
- SAW and SMART compute independently for side-by-side comparison (`RankingDAO`), normalizing criterion weights dynamically (`w_j / sum(w)`) and mapping final scores to fixed thresholds (`>= 0.8` Sangat Puas, `>= 0.6` Puas, `>= 0.4` Cukup Puas, `< 0.4` Kurang Puas).
- Opening `FormHasilSAW` or `FormHasilSMART` computes in memory only; clicking Save wipes and re-inserts `detail_*` and `hasil_*`.
- Guard these math edge cases when touching calculations: `totalBobot == 0` is unguarded, and `getMin`/`getMax` scan all alternatives (missing ratings return `0.0`) while scoring skips incomplete alternatives, so one unrated alternative pulls `min` to `0.0` and still enters the ranking at `0.0000`.
- `FormPerhitunganSAW` omits `formOpen()`, so its tables stay stale after data edits until restart.

## Reports and the 6-criteria pivot

- Reporting and pivoted queries hardcode 6 criteria (`C1` to `C6`: Lokasi, Pelayanan, Harga, Kebersihan, Fasilitas, Kenyamanan). Any criterion rename, reorder, addition, or removal requires updating all five coupled sites together or refactoring off the fixed pivot:
  1. `HasilSAWDAO`, `HasilSMARTDAO`, and `NilaiAlternatifDAO` (`CASE WHEN k.kode_kriteria = 'C1'..'C6'`)
  2. `src/com/spk/model/Report.java` (fixed fields)
  3. `src/com/spk/tablemodel/TabModReport.java` (fixed headers, plus `String.format` on raw values)
  4. `src/com/spk/dao/ReportDAO.java` (caches `header1`..`header6` once in its constructor from `KriteriaService`)
  5. `ReportNilaiAlternatif.jrxml`, `ReportHasilSAW.jrxml`, and `ReportHasilSMART.jrxml` (6-column SQL pivot and `$P{header1..6}`)
- Compile the matching `.jasper` binary under `src/com/spk/report/` after every `.jrxml` edit because `ReportDAO` loads precompiled `.jasper` files, not `.jrxml`. Templates use `language="groovy"`, relative logo `../assets/Logo.png`, and `REPORT_FORMAT` (`"XLSX"` hides title, page header, and footer).

## Known landmines

- `FormUserProfile.java` requests `"User.svg"`, while `src/com/spk/assets/` has lowercase `user.svg` (fails on case-sensitive Linux filesystems).
- `AlternatifDAO.generateKodeAlternatif` and `KriteriaDAO.generateKodeKriteria` parse `kode.substring(1)` as an integer; keep codes as a 1-letter prefix plus digits.
- `MainForm.java` schedules its clock `Timer` at `1` ms instead of `1000` ms on the EDT.
- `FormInputSubKriteria.java` calls `replaceAll(".0", "")` (unquoted regex `.` corrupts values like `10.0`), validates names globally across criteria, and triggers `insertData()` on Enter even during edit.
- `FormInputKriteria.java` casts `(int) model.getBobot()` on edit, truncating decimal weights.
- `FormInputNilai.java` matches alternatives by `namaPelanggan` string instead of `id_alternatif`.
- `Pagination.lastPage()` sets `currentPage = 0` when `totalItems == 0` (negative SQL `OFFSET`), pagination buttons drop active search filters, and `ReportHasilSAW`/`ReportHasilSMART` omit `tblModel.setRowOffset(offset)`.

## Git

- Write commit messages in Conventional Commits format (`type(scope): summary`, such as `feat:`, `fix:`, `refactor:`, `docs:`, `chore:`).
