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
        String customSys = System.getProperty("spk.report.dir");
        if (customSys != null && !customSys.isBlank()) {
            return Path.of(customSys).toAbsolutePath().normalize();
        }
        String configured = props.getProperty("report.dir", "").trim();
        if (!configured.isEmpty()
                && !"downloads".equalsIgnoreCase(configured)
                && !"./reports".equalsIgnoreCase(configured)) {
            return Path.of(configured).toAbsolutePath().normalize();
        }
        Path userHome = Path.of(System.getProperty("user.home", "."));
        Path downloads = userHome.resolve("Downloads");
        if (Files.isDirectory(downloads)) {
            return downloads.toAbsolutePath().normalize();
        }
        return userHome.toAbsolutePath().normalize();
    }

    public String getLogoClasspath() {
        return props.getProperty("logo.classpath", "/images/Logo.png");
    }

    public String getPdfHotelLogoClasspath() {
        return props.getProperty("hotel.logo.classpath", "/images/hotel_logo_pdf.png");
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
