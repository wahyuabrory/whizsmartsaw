# whizps-dss

Java 11 Swing desktop decision support system (DSS) for evaluating hotel service quality at Grand Whiz Poins Simatupang using Simple Additive Weighting (SAW) and Simple Multi Attribute Rating Technique (SMART).

## Prerequisites

- JDK 11 or newer (`javac` and `java` on `PATH`)
- MySQL 8.x (or MariaDB compatible with MySQL Connector/J)
- Optional: Apache NetBeans or Apache Ant

All Java library JARs are bundled under `lib/` and listed in `lib/nblibraries.properties`.

## Database setup

1. Start your local MySQL server.
2. Import the schema and sample data from `db_spk_saw_smart_hotel.sql`:

   ```bash
   mysql -u root < db_spk_saw_smart_hotel.sql
   ```

   To start with an empty database and no seed rows, import `docs/db_spk_saw_smart_hotel (Structure Only).sql` instead.

3. Check `resources/config.properties` (`db.host`, `db.port`, `db.name`, `db.user`, `db.password`) and update it if your local MySQL credentials differ from the defaults (`localhost:3306`, `db_spk_saw_smart_hotel`, `root`, empty password).

## Build and run

`build/` is gitignored, so a fresh clone must be compiled once before running. Always launch the app from the repository root so `Main.java` can load `resources/fonts/Poppins-Regular.ttf` and `ReportDAO.java` can load `src/com/spk/report/*.jasper`.

### NetBeans

1. Open the cloned repository folder as a NetBeans project.
2. On JDK 17 or newer, open **Project Properties > Run > VM Options** and remove `--illegal-access=deny`.
3. Press `F6` to build and run (`com.spk.main.Main`).

### Linux / macOS CLI

```bash
CP=$(find lib -name '*.jar' | paste -sd:)
mkdir -p build/classes

javac --release 11 -encoding UTF-8 -cp "$CP" -d build/classes $(find src -name '*.java')
java -cp "build/classes:resources:src:$CP" com.spk.main.Main
```

### Windows PowerShell CLI

```powershell
$cp = (Get-ChildItem lib -Recurse -Filter *.jar).FullName -join ';'
New-Item -ItemType Directory -Force build\classes | Out-Null

$sources = (Get-ChildItem src -Recurse -Filter *.java).FullName
javac --release 11 -encoding UTF-8 -cp $cp -d build\classes $sources
java -cp "build\classes;resources;src;$cp" com.spk.main.Main
```

### Apache Ant

Linux / macOS (passes `-Dlibraries.path` to override Windows backslashes in `nbproject/project.xml`, and clears `run.jvmargs` for JDK 17+):

```bash
ant -Dlibraries.path=lib/nblibraries.properties compile
ant -Dlibraries.path=lib/nblibraries.properties -Drun.jvmargs= run
```

Windows:

```powershell
ant -Drun.jvmargs= run
```

## Application walkthrough

### Sign in and roles

- `db_spk_saw_smart_hotel.sql` seeds an `admin` account (`ADMIN` role) with a BCrypt password hash.
- Public registration (`FormRegister`) is only enabled when the `user` table is empty. To create the first admin account from the UI, import the structure-only dump or clear the `user` table before launching.
- Navigation visibility by role (`ADMIN` vs `USER`) is configured in `src/com/spk/main/Menu.java`.

### Evaluation workflow

1. **Master data.** Manage criteria (`Kriteria`), sub-criteria (`Sub Kriteria`), and alternatives (`Alternatif`).
2. **Scoring.** Enter sub-criterion ratings for each alternative in `Input Nilai` (`FormInputNilai`).
3. **SAW and SMART calculation.** Review normalized matrices in `Perhitungan SAW` and `Perhitungan SMART`, then open `Hasil SAW` and `Hasil SMART` and click **Save** to write scores and rankings to the database. Opening these screens computes in memory only until saved.
4. **Comparison and reports.** Compare SAW and SMART rankings in `Ranking` (`FormRanking`) and preview or export PDF/Excel reports from the `Report` screens.

## Repository layout

- `src/com/spk/`: Hand-coded Java Swing UI (`form/`, `auth/`, `main/`), data layers (`model/`, `service/`, `dao/`, `tablemodel/`), JasperReports templates and compiled binaries (`report/`), themes (`themes/`), icons (`assets/`), and helpers (`config/`, `utils/`).
- `resources/`: Runtime configuration (`config.properties`) and bundled fonts (`fonts/`).
- `lib/`: Bundled JAR dependencies and `nblibraries.properties`.
- `nbproject/`, `build.xml`, `manifest.mf`: NetBeans Ant project metadata.
- `db_spk_saw_smart_hotel.sql`: Full MySQL schema with seed data.
- `docs/`: Structure-only SQL dump, criteria spreadsheet, and logo assets.

## Working with this repo

- **JasperReports.** `ReportDAO` loads precompiled `.jasper` files from `src/com/spk/report/`. Recompile the matching `.jasper` binary after editing any `.jrxml` template.
- **Schema changes.** Keep `db_spk_saw_smart_hotel.sql` and `docs/db_spk_saw_smart_hotel (Structure Only).sql` in sync.
- **Commits.** Write commit messages in Conventional Commits format (`feat:`, `fix:`, `refactor:`, `docs:`, `chore:`).
- **Codebase internals.** Read [AGENTS.md](AGENTS.md) for wiring conventions, SAW/SMART calculation edge cases, the 6-criteria report pivot, and known landmines.
