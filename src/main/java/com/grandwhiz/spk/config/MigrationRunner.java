package com.grandwhiz.spk.config;

import com.grandwhiz.spk.util.DataAccessException;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runner migrasi skema Flyway otomatis saat startup aplikasi.
 */
public final class MigrationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(MigrationRunner.class);

    private MigrationRunner() {
    }

    public static void migrate(DatabaseManager dbManager) {
        try {
            Flyway flyway = Flyway.configure()
                    .dataSource(dbManager.getJdbcUrl(), null, null)
                    .locations("classpath:db/migration")
                    .load();
            var result = flyway.migrate();
            enforceSingleFileJournalMode(dbManager);
            LOG.info("Migrasi Flyway selesai (executed={}, targetSchema={})",
                    result.migrationsExecuted, result.targetSchemaVersion);
        } catch (FlywayException ex) {
            throw new DataAccessException("Gagal menjalankan migrasi skema basis data", ex);
        }
    }

    private static void enforceSingleFileJournalMode(DatabaseManager dbManager) {
        try (Connection conn = dbManager.openConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA journal_mode = DELETE;");
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mengonfigurasi journal_mode=DELETE pada SQLite", ex);
        }
    }
}
