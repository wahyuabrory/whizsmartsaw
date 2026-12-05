# SPK Grand Whiz

SPK Grand Whiz is a desktop app that helps staff and managers at Hotel Grand Whiz Poins Simatupang decide which hotel services to improve first. It uses guest survey scores to rank services such as front desk, housekeeping, and room service for each evaluation period.

Enter scores by hand or import survey responses from a CSV or Excel file. Administrators can manage the criteria, set weights for each evaluation period, and finalize results. Managers can review rankings, compare finalized periods, and export PDF reports. The app stores survey data and results in MySQL.

## Try it with sample data

First, [run the app with a local MySQL database](#run-from-source). Use a fresh demo database, not one that contains hotel data.

The app interface is in Indonesian. The steps below use the labels you see on screen.

1. On a new database, sign in as `admin` with the initial password `admin123`. Change the default passwords before using real hotel data.
2. Open **Periode Evaluasi** and select **Periode Baru**. New periods inherit the default weights from **Kriteria & Bobot**. To change weights for this period, select its row, open **Atur Bobot Periode**, and select **Simpan Bobot** when finished.
3. Open **Input & Impor Kuesioner** and select **Impor (.csv/.xlsx)**. Open the [sample survey workbook](samples/data_kuesioner_bab4_50resp.xlsx) and select **Terapkan Data Valid** after the preview shows no errors. The sample uses the criteria and service units that come with a fresh database.
4. Select **Hitung Penilaian** and review the rankings in **Hasil Penilaian**.
5. To save a PDF, open **Laporan Resmi (PDF)** and select **Ekspor Laporan PDF**. You can export a draft. When the results are approved, select **Kunci Periode (Final)** in **Hasil Penilaian** to lock them. Use **Perbandingan Periode** to compare two finalized periods.

For your own survey, use **Templat .csv** or **Templat .xlsx** in **Input & Impor Kuesioner**. Download a new template if the active criteria change.

## How scores become rankings

The app starts with SERVQUAL criteria such as reliability and responsiveness. SMART converts their relative importance into weights. SAW normalizes each score based on whether a higher or lower value is better, then adds the weighted scores to rank the services.

## Run from source

You need JDK 21 or later, Apache Maven, and a MySQL server. Set `JAVA_HOME` to your JDK folder and put its `bin` directory on `PATH`. Run `mvn -v` to verify which Java version Maven uses.

For a local demo, use the MySQL service in [docker-compose.yml](docker-compose.yml) with Docker Compose. Run these commands from the project folder. Wait for MySQL to show as healthy before starting the app.

```sh
docker compose up -d mysql
docker compose ps mysql
```

Copy [config/db.properties.example](config/db.properties.example) to `config/db.properties` if the file does not exist. The example matches the demo service. To use a different server, enter its connection settings instead. Keep the demo credentials out of shared environments and do not commit your local settings.

Build the JAR without running tests against the configured database:

```sh
mvn -DskipTests package
```

From the project folder, run the command below. Replace `VERSION` with the version in the JAR filename under `target/`. Use the file that does not start with `original-`.

```sh
java -jar target/spk-servqual-smart-saw-VERSION.jar
```

At startup, Flyway applies the MySQL schema and seed data to the configured database. Use a fresh MySQL database for the demo. The app does not import data from the old SQLite database.

If you are upgrading from an earlier MySQL build, the initial Flyway migration changed. An existing schema can fail checksum validation. Keep the original database intact and use a separate schema to try this build. Do not use Flyway repair as a substitute for an upgrade plan.

The [Windows packaging script](scripts/build-portable-exe.ps1) still expects the old JAR name. Use the JAR launch above until the script is updated.

## For developers

The app uses Java Swing and FlatLaf for the interface, MySQL and Flyway for storage and migrations, and OpenPDF for reports. See [pom.xml](pom.xml) for dependencies and build settings. To run the tests without using a database, run `mvn "-Dtest=!MySqlRepositoryIntegrationTest" test`. Run the MySQL integration test only against a disposable database. It applies migrations and deletes test data.

Start with [MainApp](src/main/java/com/grandwhiz/spk/app/MainApp.java) for startup, [SmartSawCalculator](src/main/java/com/grandwhiz/spk/service/SmartSawCalculator.java) for rankings, or [PdfReportService](src/main/java/com/grandwhiz/spk/service/PdfReportService.java) for report export.
