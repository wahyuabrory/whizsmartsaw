package com.grandwhiz.spk.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.grandwhiz.spk.config.AppConfig;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.ImportPreviewResult;
import com.grandwhiz.spk.model.PeriodStatus;
import com.grandwhiz.spk.model.Role;
import com.grandwhiz.spk.model.SmartSawOutput;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.util.SessionContext;
import com.grandwhiz.spk.util.ValidationException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Uji integrasi langsung terhadap MySQL 8.x + Flyway (otomatis terlewati jika peladen MySQL belum aktif).
 */
class MySqlRepositoryIntegrationTest {

    @TempDir
    Path tempDir;

    private DatabaseConfig dbConfig;
    private static final String TEST_PERIOD_CODE = "IT-2026-Q9";

    @AfterEach
    void cleanupTestPeriod() {
        deleteTestPeriodRows();
        SessionContext.clear();
    }

    private void deleteTestPeriodRows() {
        if (dbConfig != null && dbConfig.testConnection()) {
            try (Connection conn = dbConfig.openConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "DELETE FROM evaluation_periods WHERE period_code = ?")) {
                ps.setString(1, TEST_PERIOD_CODE);
                ps.executeUpdate();
            } catch (Exception ignored) {
            }
        }
    }

    @Test
    void endToEndMysqlFlywayImportCalculationFinalizationAndPdf() throws Exception {
        AppConfig appConfig = AppConfig.load();
        dbConfig = DatabaseConfig.fromAppConfig(appConfig);
        assumeTrue(dbConfig.testConnection(), "Lewati integrasi MySQL karena peladen MySQL belum aktif");

        FlywayMigrator.migrate(dbConfig);
        ServiceRegistry.initialize(appConfig, dbConfig);
        ServiceRegistry reg = ServiceRegistry.getInstance();

        User admin = reg.getAuthService().login("admin", "admin123");
        assertEquals(Role.ADMIN, admin.role());
        assertTrue(BCrypt.checkpw("admin123", admin.passwordHash()));
        assertEquals(5, reg.getMasterDataService().listCriteria().size());
        assertEquals(6, reg.getMasterDataService().listActiveUnits().size());
        assertEquals(30, reg.getMasterDataService().listQuestionnaireItems(null).size());

        deleteTestPeriodRows();
        EvaluationPeriod created = reg.getEvaluationService().createPeriod(
                TEST_PERIOD_CODE, "Uji Integrasi BAB IV",
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));

        reg.getEvaluationService().savePeriodWeights(created.id(), new int[]{80, 95, 85, 75, 65});

        Path bab4Xlsx = Path.of("samples", "data_kuesioner_bab4_50resp.xlsx");
        if (Files.isRegularFile(bab4Xlsx)) {
            ImportPreviewResult preview = reg.getImportParserService().parseFile(
                    bab4Xlsx,
                    reg.getMasterDataService().listActiveUnits(),
                    reg.getMasterDataService().listCriteria(),
                    null);
            assertFalse(preview.hasErrors());
            int savedRows = reg.getEvaluationService().applyImportResult(created.id(), preview);
            assertEquals(300, savedRows);

            SmartSawOutput out = reg.getEvaluationService()
                    .executeCalculation(created.id(), true, "Finalisasi uji integrasi");
            assertEquals(6, out.rankedDetails().size());
            assertEquals("A1", out.getTopRanked().unitCode());
            assertEquals("A4", out.getBottomRanked().unitCode());

            EvaluationPeriod locked = reg.getEvaluationService().findPeriodById(created.id()).orElseThrow();
            assertEquals(PeriodStatus.FINAL, locked.status());
            assertThrows(ValidationException.class, () ->
                    reg.getEvaluationService().savePeriodWeights(created.id(), new int[]{20, 20, 20, 20, 20}));

            Path pdfPath = tempDir.resolve("test_report.pdf");
            reg.getPdfReportService().exportOfficialReport(appConfig, locked, out, pdfPath);
            assertTrue(Files.isRegularFile(pdfPath));
            assertTrue(Files.size(pdfPath) > 5000);
        }
    }
}
