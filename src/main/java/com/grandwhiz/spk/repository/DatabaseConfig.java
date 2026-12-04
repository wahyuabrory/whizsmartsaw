package com.grandwhiz.spk.repository;

import com.grandwhiz.spk.config.AppConfig;
import com.grandwhiz.spk.util.DataAccessException;
import com.mysql.cj.jdbc.MysqlDataSource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Properties;
import javax.sql.DataSource;

/**
 * Pengelola konfigurasi koneksi MySQL eksternal (./config/db.properties) serta transaksi JDBC ACID.
 */
public class DatabaseConfig {

    @FunctionalInterface
    public interface SqlTransactionCallback<T> {
        T execute(Connection conn) throws SQLException;
    }

    private final String host;
    private final int port;
    private final String databaseName;
    private final String username;
    private final String password;
    private final boolean useSsl;
    private final boolean allowPublicKeyRetrieval;
    private final MysqlDataSource dataSource;

    public DatabaseConfig(
            String host,
            int port,
            String databaseName,
            String username,
            String password,
            boolean useSsl,
            boolean allowPublicKeyRetrieval) {
        this.host = requireNonBlank(host, "db.host");
        this.port = port > 0 ? port : 3306;
        this.databaseName = requireNonBlank(databaseName, "db.name");
        this.username = requireNonBlank(username, "db.user");
        this.password = Objects.requireNonNullElse(password, "");
        this.useSsl = useSsl;
        this.allowPublicKeyRetrieval = allowPublicKeyRetrieval;
        this.dataSource = createDataSource();
    }

    public static DatabaseConfig fromAppConfig(AppConfig appConfig) {
        Properties props = new Properties();
        Path dbFile = appConfig.getDbConfigPath();
        if (Files.isRegularFile(dbFile)) {
            try (InputStream is = Files.newInputStream(dbFile)) {
                props.load(is);
            } catch (IOException ex) {
                throw new DataAccessException("Gagal membaca berkas konfigurasi MySQL: " + dbFile, ex);
            }
        }
        String host = overrideEnv("SPK_DB_HOST", props.getProperty("db.host", "localhost"));
        int port = parseIntSafe(overrideEnv("SPK_DB_PORT", props.getProperty("db.port", "3306")), 3306);
        String name = overrideEnv("SPK_DB_NAME", props.getProperty("db.name", "spk_grandwhiz"));
        String user = overrideEnv("SPK_DB_USER", props.getProperty("db.user", "spk_app"));
        String pass = overrideEnv("SPK_DB_PASSWORD", props.getProperty("db.password", ""));
        boolean ssl = Boolean.parseBoolean(overrideEnv("SPK_DB_USE_SSL", props.getProperty("db.useSsl", "false")));
        boolean pubKey = Boolean.parseBoolean(
                overrideEnv("SPK_DB_ALLOW_PUBLIC_KEY", props.getProperty("db.allowPublicKeyRetrieval", "true")));

        if (!Files.isRegularFile(dbFile) && (pass == null || pass.isEmpty())
                && System.getenv("SPK_DB_PASSWORD") == null) {
            throw new DataAccessException(
                    "Berkas konfigurasi MySQL tidak ditemukan di " + dbFile
                            + ". Salin config/db.properties.example menjadi config/db.properties.");
        }
        return new DatabaseConfig(host, port, name, user, pass, ssl, pubKey);
    }

    private MysqlDataSource createDataSource() {
        MysqlDataSource ds = new MysqlDataSource();
        ds.setServerName(host);
        ds.setPortNumber(port);
        ds.setDatabaseName(databaseName);
        ds.setUser(username);
        ds.setPassword(password);
        try {
            ds.setUseSSL(useSsl);
            ds.setAllowPublicKeyRetrieval(allowPublicKeyRetrieval);
            ds.setServerTimezone("Asia/Jakarta");
            ds.setCharacterEncoding("utf8");
            ds.setConnectTimeout(5000);
            ds.setSocketTimeout(15000);
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mengonfigurasi MysqlDataSource", ex);
        }
        return ds;
    }

    public DataSource getDataSource() {
        return dataSource;
    }

    public Connection openConnection() throws SQLException {
        return dataSource.getConnection();
    }

    public boolean testConnection() {
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next();
        } catch (SQLException ex) {
            return false;
        }
    }

    public <T> T executeInTransaction(SqlTransactionCallback<T> callback) {
        try (Connection conn = openConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = callback.execute(conn);
                conn.commit();
                return result;
            } catch (SQLException | RuntimeException ex) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
                if (ex instanceof RuntimeException re) {
                    throw re;
                }
                throw new DataAccessException("Transaksi basis data gagal: " + ex.getMessage(), ex);
            } finally {
                try {
                    conn.setAutoCommit(originalAutoCommit);
                } catch (SQLException ignored) {
                }
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membuka koneksi MySQL ke " + host + ":" + port, ex);
        }
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String getDatabaseName() {
        return databaseName;
    }

    public String getConnectionSummary() {
        return "MySQL: " + host + ":" + port + "/" + databaseName;
    }

    private static String overrideEnv(String envKey, String fallback) {
        String env = System.getenv(envKey);
        return (env != null && !env.isBlank()) ? env.trim() : fallback;
    }

    private static String requireNonBlank(String value, String propName) {
        if (value == null || value.isBlank()) {
            throw new DataAccessException("Properti konfigurasi " + propName + " tidak boleh kosong");
        }
        return value.trim();
    }

    private static int parseIntSafe(String raw, int fallback) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (Exception ex) {
            return fallback;
        }
    }
}
