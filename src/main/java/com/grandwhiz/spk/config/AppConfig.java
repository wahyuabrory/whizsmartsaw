package com.grandwhiz.spk.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Loader konfigurasi aplikasi dari classpath (/config/app.properties)
 * dengan dukungan override opsional di ./config/app.properties.
 */
public final class AppConfig {

    private static final Logger LOG = LoggerFactory.getLogger(AppConfig.class);
    private static final String DEFAULT_RESOURCE = "/config/app.properties";
    private static final Path EXTERNAL_OVERRIDE = Paths.get("config", "app.properties");
    private static final Properties PROPERTIES = new Properties();
    private static boolean initialized = false;

    private AppConfig() {
    }

    public static synchronized void load() {
        if (initialized) {
            return;
        }
        PROPERTIES.clear();
        try (InputStream in = AppConfig.class.getResourceAsStream(DEFAULT_RESOURCE)) {
            if (in != null) {
                try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                    PROPERTIES.load(reader);
                }
            }
        } catch (IOException ex) {
            LOG.warn("Gagal memuat konfigurasi default {}", DEFAULT_RESOURCE, ex);
        }

        if (Files.isRegularFile(EXTERNAL_OVERRIDE)) {
            try (InputStream in = Files.newInputStream(EXTERNAL_OVERRIDE);
                 InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                PROPERTIES.load(reader);
                LOG.info("Memuat konfigurasi override eksternal dari {}", EXTERNAL_OVERRIDE);
            } catch (IOException ex) {
                LOG.warn("Gagal memuat override konfigurasi {}", EXTERNAL_OVERRIDE, ex);
            }
        }
        initialized = true;
    }

    public static String get(String key) {
        if (!initialized) {
            load();
        }
        return PROPERTIES.getProperty(key, "");
    }

    public static String get(String key, String defaultValue) {
        if (!initialized) {
            load();
        }
        return PROPERTIES.getProperty(key, defaultValue);
    }

    public static Path getDbPath() {
        return Paths.get(get("db.path", "./data/spk_grandwhiz.db"));
    }

    public static Path getReportsDir() {
        return Paths.get(get("reports.dir", "./reports"));
    }

    public static Path getBackupDir() {
        return Paths.get(get("backup.dir", "./backups"));
    }

    public static void ensureRuntimeDirectories() {
        try {
            Path dbParent = getDbPath().toAbsolutePath().normalize().getParent();
            if (dbParent != null) {
                Files.createDirectories(dbParent);
            }
            Files.createDirectories(getReportsDir());
            Files.createDirectories(getBackupDir());
            Files.createDirectories(Paths.get("logs"));
        } catch (IOException ex) {
            throw new IllegalStateException("Gagal menyiapkan direktori runtime aplikasi", ex);
        }
    }
}
