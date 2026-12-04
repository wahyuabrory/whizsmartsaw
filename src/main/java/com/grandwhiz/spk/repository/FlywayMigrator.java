package com.grandwhiz.spk.repository;

import com.grandwhiz.spk.util.DataAccessException;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.output.MigrateResult;

/**
 * Runner migrasi skema dan data master MySQL secara terotomasi saat startup via Flyway.
 */
public final class FlywayMigrator {

    private FlywayMigrator() {
    }

    public static MigrateResult migrate(DatabaseConfig dbConfig) {
        try {
            Flyway flyway = Flyway.configure()
                    .dataSource(dbConfig.getDataSource())
                    .locations("classpath:db/migration")
                    .baselineOnMigrate(true)
                    .validateOnMigrate(true)
                    .load();
            return flyway.migrate();
        } catch (FlywayException ex) {
            throw new DataAccessException(
                    "Gagal menjalankan migrasi Flyway pada " + dbConfig.getConnectionSummary()
                            + ". Pastikan layanan MySQL aktif dan kredensial config/db.properties benar.",
                    ex);
        }
    }
}
