# whizps-dss — SPK Penilaian Tingkat Pelayanan Hotel Grand Whiz Poins Simatupang

Aplikasi desktop Java (*offline-first*) untuk mengevaluasi dan memeringkat tingkat kepuasan pelanggan pada enam jenis pelayanan utama Hotel Grand Whiz Poins Simatupang (Intiwhiz Hospitality Management) menggunakan dimensi **SERVQUAL** dengan kombinasi metode **SMART** (pembobotan kriteria) dan **SAW** (normalisasi dan pemeringkatan).

## Teknologi & Arsitektur

- **Bahasa & Runtime:** Java 21 LTS
- **Build & Lingkungan Pengembangan:** Apache Maven `3.9.9` + Visual Studio Code (*Extension Pack for Java*)
- **UI Desktop:** Java Swing + FlatLaf (`3.5.x`) + MigLayout (`11.x`) + Raven Modal Dialog (`Drawer`, `ModalDialog`, `Toast`)
- **Basis Data & Migrasi:** Embedded SQLite (`sqlite-jdbc`) + Flyway (`10.x`)
- **Pelaporan & Visualisasi:** OpenPDF (`2.0.x`) + JFreeChart (`1.5.x`)
- **Keamanan & Logging:** jBCrypt + SLF4J + Logback + JUnit 5

## Cara Menjalankan di Visual Studio Code

1. Buka folder proyek ini di **Visual Studio Code**.
2. Untuk menjalankan langsung dari VS Code, tekan `F5` (konfigurasi `Run SPK Grand Whiz (MainApp)`).
3. Atau gunakan Maven via terminal:

```powershell
# Kompilasi dan jalankan unit test
mvn clean test

# Build Fat JAR portabel
mvn clean package

# Jalankan aplikasi dari Fat JAR
java -jar target/spk-grandwhiz-1.0.0.jar
```

> **Catatan Tahap Pengembangan:** Saat ini repositori berada pada fondasi **Fase 0.5** (migrasi struktur Maven/VS Code dan UI Shell identik *whizps-dss* sebelum implementasi penuh logika SQLite/Flyway dan kalkulasi SMART–SAW pada Fase 1–2).
