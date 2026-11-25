package com.grandwhiz.spk.config;

import com.grandwhiz.spk.util.AppException;
import com.grandwhiz.spk.util.DataAccessException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;
import org.sqlite.SQLiteConfig;

/**
 * Pengelola koneksi JDBC SQLite tertanam dan transaksi atomik.
 */
public final class DatabaseManager {

    @FunctionalInterface
    public interface SqlTransactionCallback<T> {
        T doInTransaction(Connection connection) throws SQLException;
    }

    private final Path dbPath;
    private final String jdbcUrl;

    public DatabaseManager(Path dbPath) {
        this.dbPath = Objects.requireNonNull(dbPath, "Path basis data tidak boleh null")
                .toAbsolutePath()
                .normalize();
        this.jdbcUrl = "jdbc:sqlite:" + this.dbPath;
    }

    public static DatabaseManager createDefault() {
        return new DatabaseManager(AppConfig.getDbPath());
    }

    public Path getDbPath() {
        return dbPath;
    }

    public String getJdbcUrl() {
        return jdbcUrl;
    }

    public Connection openConnection() {
        try {
            Path parent = dbPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            SQLiteConfig config = new SQLiteConfig();
            config.enforceForeignKeys(true);
            config.setBusyTimeout(5000);
            config.setJournalMode(SQLiteConfig.JournalMode.DELETE);
            return DriverManager.getConnection(jdbcUrl, config.toProperties());
        } catch (IOException ex) {
            throw new DataAccessException("Gagal membuat direktori basis data: " + dbPath, ex);
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membuka koneksi basis data SQLite", ex);
        }
    }

    public <T> T executeInTransaction(SqlTransactionCallback<T> callback) {
        try (Connection conn = openConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = callback.doInTransaction(conn);
                conn.commit();
                return result;
            } catch (AppException ex) {
                rollbackQuietly(conn, ex);
                throw ex;
            } catch (SQLException ex) {
                rollbackQuietly(conn, ex);
                throw new DataAccessException("Transaksi basis data gagal: " + ex.getMessage(), ex);
            } catch (RuntimeException ex) {
                rollbackQuietly(conn, ex);
                throw ex;
            } finally {
                try {
                    conn.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // Koneksi akan segera ditutup oleh try-with-resources.
                }
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mengelola koneksi transaksi SQLite", ex);
        }
    }

    private void rollbackQuietly(Connection conn, Throwable primary) {
        try {
            conn.rollback();
        } catch (SQLException rollbackEx) {
            primary.addSuppressed(rollbackEx);
        }
    }
}
