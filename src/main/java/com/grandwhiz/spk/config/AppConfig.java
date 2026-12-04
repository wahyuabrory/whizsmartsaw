package com.grandwhiz.spk.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Konfigurasi global metadata aplikasi SPK dari classpath dan lingkungan.
 */
public final class AppConfig {

    private final Properties props = new Properties();

    private AppConfig() {
        try (InputStream is = AppConfig.class.getResourceAsStream("/config/app.properties")) {
            if (is != null) {
                props.load(is);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Gagal memuat /config/app.properties", ex);
        }
    }

    public static AppConfig load() {
        return new AppConfig();
    }

    public String getAppName() {
        return props.getProperty("app.name", "SPK Evaluasi Kepuasan Layanan Hotel");
    }

    public String getAppVersion() {
        return props.getProperty("app.version", "1.0.0");
    }

    public String getHotelName() {
        return props.getProperty("hotel.name", "Hotel Grand Whiz Poins Simatupang");
    }

    public String getHotelAddress() {
        return props.getProperty(
                "hotel.address",
                "Jl. R.A. Kartini No. 1, Lebak Bulus, Cilandak, Jakarta Selatan 12440");
    }

    public Path getReportDirectory() {
        return Path.of(props.getProperty("report.dir", "./reports")).toAbsolutePath().normalize();
    }

    public String getLogoClasspath() {
        return props.getProperty("logo.classpath", "/images/Logo.png");
    }

    public Path getDbConfigPath() {
        String custom = System.getProperty("spk.db.config");
        if (custom != null && !custom.isBlank()) {
            return Path.of(custom).toAbsolutePath().normalize();
        }
        Path configured = Path.of(props.getProperty("db.config.path", "./config/db.properties"));
        if (Files.isRegularFile(configured)) {
            return configured.toAbsolutePath().normalize();
        }
        Path subProgram = Path.of("./program/config/db.properties");
        if (Files.isRegularFile(subProgram)) {
            return subProgram.toAbsolutePath().normalize();
        }
        return configured.toAbsolutePath().normalize();
    }
}
