package com.grandwhiz.spk.service;

import com.grandwhiz.spk.config.DatabaseManager;
import com.grandwhiz.spk.util.DataAccessException;
import com.grandwhiz.spk.util.ValidationException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import org.sqlite.SQLiteConfig;

/**
 * Layanan pencadangan atomik basis data SQLite menggunakan perintah native VACUUM INTO
 * serta verifikasi integritas berkas hasil salinan.
 */
public class BackupService {

    private static final DateTimeFormatter FILE_TS_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    public static final class BackupResult {
        private final Path backupFile;
        private final long sizeBytes;
        private final Instant createdAt;
        private final boolean integrityOk;

        public BackupResult(Path backupFile, long sizeBytes, Instant createdAt, boolean integrityOk) {
            this.backupFile = backupFile;
            this.sizeBytes = sizeBytes;
            this.createdAt = createdAt;
            this.integrityOk = integrityOk;
        }

        public Path getBackupFile() {
            return backupFile;
        }

        public long getSizeBytes() {
            return sizeBytes;
        }

        public Instant getCreatedAt() {
            return createdAt;
        }

        public boolean isIntegrityOk() {
            return integrityOk;
        }
    }

    private final DatabaseManager databaseManager;

    public BackupService(DatabaseManager databaseManager) {
        this.databaseManager = Objects.requireNonNull(databaseManager, "DatabaseManager tidak boleh null");
    }

    public String buildDefaultBackupFileName() {
        return "spk_grandwhiz_backup_" + LocalDateTime.now().format(FILE_TS_FORMAT) + ".db";
    }

    public Path getActiveDatabasePath() {
        return databaseManager.getDbPath();
    }

    public long getActiveDatabaseSizeBytes() {
        try {
            Path path = databaseManager.getDbPath();
            return Files.isRegularFile(path) ? Files.size(path) : 0L;
        } catch (IOException ex) {
            return 0L;
        }
    }

    public BackupResult createBackup(Path targetFile) {
        AuthorizationGuard.requireAdmin();

        if (targetFile == null) {
            throw new ValidationException("Lokasi berkas tujuan backup wajib dipilih.");
        }
        Path resolvedTarget = targetFile.toAbsolutePath().normalize();
        if (resolvedTarget.equals(databaseManager.getDbPath())) {
            throw new ValidationException("File backup tidak boleh menimpa berkas basis data yang sedang aktif.");
        }

        try {
            Path parent = resolvedTarget.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
        } catch (IOException ex) {
            throw new DataAccessException("Gagal membuat folder backup: " + resolvedTarget.getParent(), ex);
        }

        Path tempBackup = resolvedTarget.resolveSibling(resolvedTarget.getFileName() + ".tmp");
        try {
            Files.deleteIfExists(tempBackup);
            try (Connection conn = databaseManager.openConnection();
                 PreparedStatement ps = conn.prepareStatement("VACUUM INTO ?")) {
                ps.setString(1, tempBackup.toString());
                ps.execute();
            }

            boolean integrityOk = verifyIntegrity(tempBackup);
            if (!integrityOk) {
                throw new DataAccessException("Verifikasi integritas berkas backup SQLite gagal.");
            }

            Files.move(tempBackup, resolvedTarget, StandardCopyOption.REPLACE_EXISTING);
            long size = Files.size(resolvedTarget);
            return new BackupResult(resolvedTarget, size, Instant.now(), true);
        } catch (SQLException | IOException ex) {
            throw new DataAccessException("Gagal membuat backup basis data: " + ex.getMessage(), ex);
        } finally {
            try {
                Files.deleteIfExists(tempBackup);
            } catch (IOException ignored) {
                // Abaikan kegagalan hapus file temporer.
            }
        }
    }

    private boolean verifyIntegrity(Path sqliteFile) throws SQLException {
        SQLiteConfig config = new SQLiteConfig();
        config.setReadOnly(true);
        config.setJournalMode(SQLiteConfig.JournalMode.DELETE);
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + sqliteFile, config.toProperties());
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA integrity_check")) {
            return rs.next() && "ok".equalsIgnoreCase(rs.getString(1));
        }
    }
}
