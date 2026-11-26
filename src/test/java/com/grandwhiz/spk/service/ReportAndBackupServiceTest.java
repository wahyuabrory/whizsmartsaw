package com.grandwhiz.spk.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grandwhiz.spk.config.DatabaseManager;
import com.grandwhiz.spk.config.MigrationRunner;
import com.grandwhiz.spk.dao.CalculationResultDao;
import com.grandwhiz.spk.dao.CriterionDao;
import com.grandwhiz.spk.dao.EvaluationPeriodDao;
import com.grandwhiz.spk.dao.EvaluationScoreDao;
import com.grandwhiz.spk.dao.ServiceAlternativeDao;
import com.grandwhiz.spk.dao.UserDao;
import com.grandwhiz.spk.model.Criterion;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.ServiceAlternative;
import com.grandwhiz.spk.model.SmartSawCalculationOutput;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.service.BackupService.BackupResult;
import com.grandwhiz.spk.service.CsvImportService.CsvImportPreview;
import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.SessionContext;
import com.grandwhiz.spk.util.ValidationException;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ReportAndBackupServiceTest {

    @TempDir
    Path tempDir;

    private AuthService authService;
    private MasterDataService masterDataService;
    private EvaluationService evaluationService;
    private CsvImportService csvImportService;
    private PdfReportService pdfReportService;
    private BackupService backupService;

    @BeforeEach
    void setUp() {
        SessionContext.clear();
        AppEventBus.clearAll();

        DatabaseManager dbManager = new DatabaseManager(tempDir.resolve("spk_active.db"));
        MigrationRunner.migrate(dbManager);

        UserDao userDao = new UserDao(dbManager);
        CriterionDao criterionDao = new CriterionDao(dbManager);
        ServiceAlternativeDao alternativeDao = new ServiceAlternativeDao(dbManager);
        EvaluationPeriodDao periodDao = new EvaluationPeriodDao(dbManager);
        EvaluationScoreDao scoreDao = new EvaluationScoreDao(dbManager);
        CalculationResultDao resultDao = new CalculationResultDao(dbManager);
        SmartSawCalculatorService calculatorService = new SmartSawCalculatorService();

        authService = new AuthService(userDao);
        masterDataService = new MasterDataService(dbManager, criterionDao, alternativeDao, calculatorService);
        evaluationService = new EvaluationService(
                dbManager, periodDao, scoreDao, resultDao, criterionDao, alternativeDao, calculatorService);
        csvImportService = new CsvImportService();
        pdfReportService = new PdfReportService();
        backupService = new BackupService(dbManager);
    }

    @AfterEach
    void tearDown() {
        SessionContext.clear();
        AppEventBus.clearAll();
    }

    @Test
    void sampleSurveyCsvParsesCleanlyAndProducesExpectedRanking() {
        authService.login("admin", "admin123");

        List<Criterion> criteria = masterDataService.listActiveCriteria();
        double[] weights = {25.0, 30.0, 20.0, 15.0, 10.0};
        for (int i = 0; i < criteria.size(); i++) {
            criteria.get(i).setRawWeight(weights[i]);
        }
        criteria = masterDataService.updateCriteriaWeightsAndTypes(criteria);
        List<ServiceAlternative> alternatives = masterDataService.listActiveAlternatives();

        EvaluationPeriod period = evaluationService.createPeriod(
                "2026-Q4", "Evaluasi Q4 2026",
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31), true);

        Path sampleCsv = Path.of("samples", "sample_survey.csv");
        assertTrue(Files.isRegularFile(sampleCsv), "samples/sample_survey.csv harus ada");

        CsvImportPreview preview = csvImportService.parseAndAggregate(sampleCsv, period.getId(), alternatives, criteria);
        assertFalse(preview.hasErrors());
        assertEquals(30, preview.getValidRows());
        assertEquals(30, preview.getAggregatedScores().size());

        evaluationService.saveScores(period.getId(), preview.getAggregatedScores());
        SmartSawCalculationOutput output = evaluationService.calculateAndSave(period.getId());

        assertEquals("A2", output.getRankedAlternatives().get(0).getAlternative().getCode());
        assertEquals("Layanan Unggulan", output.getRankedAlternatives().get(0).getStatusLabel());
        assertEquals("A4", output.getRankedAlternatives().get(5).getAlternative().getCode());
        assertEquals("Prioritas Utama Perbaikan", output.getRankedAlternatives().get(5).getStatusLabel());
        assertEquals("C3", output.getRankedAlternatives().get(5).getWeakestCriterionCode());
    }

    @Test
    void pdfReportExportProducesValidNonEmptyPdfForBothRoles() throws Exception {
        User admin = authService.login("admin", "admin123");
        EvaluationPeriod period = prepareCalculatedPeriod();
        SmartSawCalculationOutput output = evaluationService.loadSavedCalculationOutput(period.getId()).orElseThrow();

        Path adminPdf = pdfReportService.exportEvaluationReport(
                period, output, admin, tempDir.resolve("reports").resolve("laporan_admin.pdf"));
        assertTrue(Files.isRegularFile(adminPdf));
        assertTrue(Files.size(adminPdf) > 5_000, "Ukuran PDF terlalu kecil: " + Files.size(adminPdf));
        byte[] headerBytes = Files.readAllBytes(adminPdf);
        assertEquals("%PDF-", new String(headerBytes, 0, 5, StandardCharsets.US_ASCII));

        try (PdfReader reader = new PdfReader(adminPdf.toString())) {
            assertTrue(reader.getNumberOfPages() >= 1);
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            StringBuilder fullText = new StringBuilder();
            for (int page = 1; page <= reader.getNumberOfPages(); page++) {
                fullText.append(extractor.getTextFromPage(page)).append('\n');
            }
            String pdfText = fullText.toString();
            assertTrue(pdfText.contains("GRAND WHIZ POINS SIMATUPANG"), "Header hotel harus terbaca di PDF");
            assertTrue(pdfText.contains("Sigma Wj"), "Label Sigma Wj harus tercetak utuh pada encoding WinAnsi PDF");
            assertTrue(pdfText.contains("A2"));
            assertTrue(pdfText.contains("A4"));
            assertTrue(pdfText.contains("Layanan Unggulan"));
            assertTrue(pdfText.contains("PRIORITAS UTAMA PERBAIKAN"));
        }

        authService.logout();
        User manajer = authService.login("manajer", "manajer123");
        Path manajerPdf = pdfReportService.exportEvaluationReport(
                period, output, manajer, tempDir.resolve("reports").resolve("laporan_manajer.pdf"));
        assertTrue(Files.isRegularFile(manajerPdf));
        assertTrue(Files.size(manajerPdf) > 5_000);
    }

    @Test
    void backupServiceCreatesConsistentCopyAndEnforcesAdminRbac() {
        authService.login("manajer", "manajer123");
        assertThrows(ValidationException.class, () ->
                backupService.createBackup(tempDir.resolve("backups").resolve("ditolak.db")));

        authService.logout();
        authService.login("admin", "admin123");
        EvaluationPeriod period = prepareCalculatedPeriod();

        Path backupFile = tempDir.resolve("backups").resolve("spk_backup.db");
        BackupResult result = backupService.createBackup(backupFile);

        assertTrue(result.isIntegrityOk());
        assertTrue(Files.isRegularFile(backupFile));
        assertTrue(result.getSizeBytes() > 0);
        assertFalse(Files.exists(backupFile.resolveSibling("spk_backup.db-wal")));
        assertFalse(Files.exists(backupFile.resolveSibling("spk_backup.db-shm")));

        // Verifikasi file salinan bisa langsung dibuka pada instansi DatabaseManager terpisah
        DatabaseManager restoredDb = new DatabaseManager(backupFile);
        EvaluationService restoredEval = new EvaluationService(
                restoredDb,
                new EvaluationPeriodDao(restoredDb),
                new EvaluationScoreDao(restoredDb),
                new CalculationResultDao(restoredDb),
                new CriterionDao(restoredDb),
                new ServiceAlternativeDao(restoredDb),
                new SmartSawCalculatorService());

        EvaluationPeriod restoredPeriod = restoredEval.getActivePeriod().orElseThrow();
        assertEquals(period.getPeriodCode(), restoredPeriod.getPeriodCode());
        assertEquals(30, restoredEval.getScoresForPeriod(restoredPeriod.getId()).size());
        SmartSawCalculationOutput restoredOutput = restoredEval.loadSavedCalculationOutput(restoredPeriod.getId()).orElseThrow();
        assertEquals(6, restoredOutput.getRankedAlternatives().size());
        assertEquals("A2", restoredOutput.getRankedAlternatives().get(0).getAlternative().getCode());
    }

    @Test
    void coldStartMigrationCompletesWithinNfr01Limit() {
        Path freshDbPath = tempDir.resolve("cold_start.db");
        long startNs = System.nanoTime();
        DatabaseManager freshDb = new DatabaseManager(freshDbPath);
        MigrationRunner.migrate(freshDb);
        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;

        assertTrue(elapsedMs < 3_000L, "Migrasi awal NFR-01 terlalu lambat: " + elapsedMs + " ms");
        assertEquals(5, new CriterionDao(freshDb).findAllActive().size());
        assertEquals(6, new ServiceAlternativeDao(freshDb).findAllActive().size());
        assertTrue(new UserDao(freshDb).findByUsername("admin").isPresent());
        assertTrue(new UserDao(freshDb).findByUsername("manajer").isPresent());
    }

    private EvaluationPeriod prepareCalculatedPeriod() {
        List<Criterion> criteria = masterDataService.listActiveCriteria();
        List<ServiceAlternative> alternatives = masterDataService.listActiveAlternatives();
        EvaluationPeriod period = evaluationService.createPeriod(
                "2026-Q4", "Evaluasi Triwulan IV 2026",
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31), true);
        CsvImportPreview preview = csvImportService.parseAndAggregate(
                Path.of("samples", "sample_survey.csv"), period.getId(), alternatives, criteria);
        evaluationService.saveScores(period.getId(), preview.getAggregatedScores());
        evaluationService.calculateAndSave(period.getId());
        return evaluationService.getActivePeriod().orElseThrow();
    }
}
