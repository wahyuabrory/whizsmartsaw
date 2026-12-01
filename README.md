# SPK Grand Whiz

SPK Grand Whiz is a desktop app that helps staff and managers at Hotel Grand Whiz Poins Simatupang decide which hotel services to improve first. It uses guest survey scores to rank services such as front desk, housekeeping, and room service for each evaluation period.

Enter scores by hand or import survey responses from a CSV file. The results show each service's rank and weakest area. Managers can review the results and export a PDF report. The app works offline, stores data on the computer that runs it, and lets administrators back up the database.

## Try it with sample data

If you have the portable Windows package, extract the whole package and open `SPK-GrandWhiz.exe`. If you have only the source files from GitHub, see [Run from source](#run-from-source).

The app interface is in Indonesian. The steps below use the labels you see on screen.

1. On a new database, sign in as `admin` with the initial password `admin123`. Change the default passwords before using real hotel data.
2. Open **Input Skor & Periode**. Use **Periode Baru** to create an evaluation period, then select it.
3. Select **Impor CSV Responden**, then **Pilih Berkas CSV...**. Choose the [sample survey](samples/sample_survey.csv) from your local copy of the project and select **Terapkan ke Matriks**. The app averages the responses for each service and criterion.
4. Select **Hitung SMART & SAW**. View the rankings in **Hasil SMART-SAW**. To save a report, open **Laporan PDF** and select **Ekspor Laporan PDF**.

With the default weights, housekeeping ranks first and room service ranks last in this sample. To use your own survey, select **Download Template CSV** to get a file with the active criteria.

## How scores become rankings

SERVQUAL supplies the criteria, such as reliability and responsiveness. SMART converts their relative importance into weights. SAW puts the scores on a comparable scale, then adds the weighted scores to rank the services.

## Run from source

You need JDK 21 or later and Apache Maven. Set `JAVA_HOME` to your JDK folder and put its `bin` directory on `PATH` so Maven and `java` use the same JDK. From the project folder, run `mvn -v` to verify the Java version Maven uses, then build the JAR:

```sh
mvn package
```

From the project folder, run the command below. Replace `VERSION` with the version in the JAR filename under `target/`. Use the file that does not start with `original-`.

```sh
java -jar target/spk-grandwhiz-VERSION.jar
```

By default, the app creates a SQLite database in `data/` under the working directory. To try it without changing existing data, start it from a new working directory and use the JAR's absolute path.

To build the portable Windows package, use the [PowerShell packaging script](scripts/build-portable-exe.ps1). The script replaces the `dist/SPK-GrandWhiz/` build output if it already exists.

## For developers

The app uses Java Swing and FlatLaf for the interface, SQLite and Flyway for storage and migrations, and OpenPDF for reports. See [pom.xml](pom.xml) for dependencies and build settings. Use `mvn test` to run the tests without building a package.

Start with [MainApp](src/main/java/com/grandwhiz/spk/app/MainApp.java) for the startup flow or [SmartSawCalculatorService](src/main/java/com/grandwhiz/spk/service/SmartSawCalculatorService.java) for the ranking calculation.
