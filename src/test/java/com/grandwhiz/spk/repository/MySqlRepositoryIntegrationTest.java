package com.grandwhiz.spk.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.grandwhiz.spk.config.AppConfig;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.ImportPreviewResult;
import com.grandwhiz.spk.model.PeriodComparisonRow;
import com.grandwhiz.spk.model.PeriodStatus;
import com.grandwhiz.spk.model.PeriodWeight;
import com.grandwhiz.spk.model.Role;
import com.grandwhiz.spk.model.ServiceUnit;
import com.grandwhiz.spk.model.ServqualCriterion;
import com.grandwhiz.spk.model.SmartSawOutput;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.panel.CalculationPanel;
import com.grandwhiz.spk.ui.panel.DashboardPanel;
import com.grandwhiz.spk.ui.panel.MasterCriteriaPanel;
import com.grandwhiz.spk.ui.panel.MasterUnitPanel;
import com.grandwhiz.spk.ui.panel.PeriodComparisonPanel;
import com.grandwhiz.spk.ui.panel.PeriodPanel;
import com.grandwhiz.spk.ui.panel.ReportExportPanel;
import com.grandwhiz.spk.ui.panel.SurveyInputPanel;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.FormRegistry;
import com.grandwhiz.spk.ui.shell.MainShellPanel;
import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.SessionContext;
import com.grandwhiz.spk.util.ValidationException;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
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
    private static final String TEST_PERIOD_D1 = "IT2-2026-D1";
    private static final String TEST_PERIOD_D2 = "IT2-2026-D2";
    private static final String TEST_CRIT_CODE = "C6";

    @AfterEach
    void cleanupTestPeriod() {
        deleteTestPeriodRows();
        FormRegistry.clear();
        AppEventBus.clearAll();
        SessionContext.clear();
    }

    private void deleteTestPeriodRows() {
        if (dbConfig != null && dbConfig.testConnection()) {
            try (Connection conn = dbConfig.openConnection()) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM evaluation_periods WHERE period_code IN (?, ?, ?)")) {
                    ps.setString(1, TEST_PERIOD_CODE);
                    ps.setString(2, TEST_PERIOD_D1);
                    ps.setString(3, TEST_PERIOD_D2);
                    ps.executeUpdate();
                }
                Long critId = null;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT id FROM servqual_criteria WHERE code = ?")) {
                    ps.setString(1, TEST_CRIT_CODE);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            critId = rs.getLong(1);
                        }
                    }
                }
                if (critId != null) {
                    for (String tbl : new String[]{
                            "saw_calculation_criterion_values",
                            "survey_scores",
                            "period_weights",
                            "questionnaire_items"}) {
                        try (PreparedStatement ps = conn.prepareStatement(
                                "DELETE FROM " + tbl + " WHERE criteria_id = ?")) {
                            ps.setLong(1, critId);
                            ps.executeUpdate();
                        }
                    }
                    try (PreparedStatement ps = conn.prepareStatement(
                            "DELETE FROM servqual_criteria WHERE id = ?")) {
                        ps.setLong(1, critId);
                        ps.executeUpdate();
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE servqual_criteria SET is_active = 1 WHERE code IN ('C1','C2','C3','C4','C5')")) {
                    ps.executeUpdate();
                }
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

            String pdfText = extractAllPdfText(pdfPath);
            assertTrue(pdfText.contains("LAPORAN EVALUASI TINGKAT KEPUASAN LAYANAN"));
            assertTrue(pdfText.contains("1. Ringkasan Eksekutif"));
            assertTrue(pdfText.contains("2. Ruang Lingkup & Metodologi Evaluasi"));
            assertTrue(pdfText.contains("3. Rekapitulasi Bobot, Skor, dan Pemeringkatan"));
            assertTrue(pdfText.contains("Tabel 3.1 Bobot Prioritas Kriteria"));
            assertTrue(pdfText.contains("Tabel 3.2 Skor Rata-rata Dimensi Layanan"));
            assertTrue(pdfText.contains("Tabel 3.3 Matriks Normalisasi dan Peringkat Akhir"));
            assertTrue(pdfText.contains("4. Analisis Evaluatif Kinerja Layanan"));
            assertTrue(pdfText.contains("5. Rencana Tindak Lanjut (Action Plan)"));
            assertTrue(pdfText.contains("6. Pengesahan"));
            assertTrue(pdfText.contains("Nomor Dokumen"));
            assertTrue(pdfText.contains("Tanggal Laporan"));
            assertTrue(pdfText.contains("0,9913"));
            assertTrue(pdfText.contains("23,75%"));
            assertFalse(pdfText.contains("[Verifikasi audit operasional unit terkait]"));
            assertFalse(pdfText.contains("Kategori Mutu"));
            assertFalse(pdfText.contains("Sangat Baik"));
            assertFalse(pdfText.contains("Dihitung pada"));
            assertFalse(pdfText.contains("(Admin)"));
            assertFalse(pdfText.contains("Benefit & Cost"));
            assertFalse(pdfText.contains("Benefit dan Cost"));
        }
    }

    @Test
    void iterasi2FlexibleCriteriaDefaultWeightInheritanceCopyComparisonAndUiShellSmoke() throws Exception {
        AppConfig appConfig = AppConfig.load();
        dbConfig = DatabaseConfig.fromAppConfig(appConfig);
        assumeTrue(dbConfig.testConnection(), "Lewati integrasi MySQL Iterasi 2 karena peladen MySQL belum aktif");

        FlywayMigrator.migrate(dbConfig);
        ServiceRegistry.initialize(appConfig, dbConfig);
        ServiceRegistry reg = ServiceRegistry.getInstance();
        reg.getAuthService().login("admin", "admin123");
        deleteTestPeriodRows();

        // Verifikasi migrasi V3 mengisi bobot bawaan C1-C5 [80, 95, 85, 75, 65]
        List<ServqualCriterion> baseCriteria = reg.getMasterDataService().listActiveCriteria();
        assertEquals(5, baseCriteria.size());
        assertEquals(80, baseCriteria.get(0).defaultWeight());
        assertEquals(65, baseCriteria.get(4).defaultWeight());

        // Tambah kriteria baru C6 bertipe COST dengan bobot bawaan 100 (EV-02, EV-03)
        ServqualCriterion c6 = reg.getMasterDataService().createCriterion(
                TEST_CRIT_CODE, "Waktu Tunggu Check-In", "COST", 100, 6, "Kecepatan layanan meja depan");
        assertTrue(c6.isCost());
        assertEquals(6, reg.getMasterDataService().listActiveCriteria().size());
        assertEquals(36, reg.getMasterDataService().listQuestionnaireItems(null).size());

        // Buat periode DRAFT baru: harus otomatis mewarisi 6 bobot bawaan [80, 95, 85, 75, 65, 100]
        EvaluationPeriod p1 = reg.getEvaluationService().createPeriod(
                TEST_PERIOD_D1, "Uji Iterasi 2 Periode 1",
                LocalDate.of(2027, 1, 1), LocalDate.of(2027, 3, 31));
        List<PeriodWeight> inherited = reg.getEvaluationService().listPeriodWeights(p1.id());
        assertEquals(6, inherited.size());
        assertEquals(100, inherited.get(5).rawWeight());
        assertEquals(0.20, inherited.get(5).normalizedWeight(), 1e-6);

        // Sesuaikan bobot sementara lalu salin kembali bobot bawaan (EV-03)
        reg.getEvaluationService().savePeriodWeights(p1.id(), new int[]{50, 50, 50, 50, 50, 50});
        List<PeriodWeight> restored = reg.getEvaluationService().copyDefaultWeightsToDraft(p1.id());
        assertEquals(100, restored.get(5).rawWeight());
        assertEquals(0.20, restored.get(5).normalizedWeight(), 1e-6);

        // Input skor manual 6 kriteria dan finalisasi periode p1 (snapshot 6 kriteria tersimpan)
        List<ServiceUnit> activeUnits = reg.getMasterDataService().listActiveUnits();
        for (int i = 0; i < activeUnits.size(); i++) {
            int waitScore = (i == 0) ? 2 : 4;
            reg.getEvaluationService().saveManualRespondentScores(
                    p1.id(), "R-IT1", activeUnits.get(i).id(), new int[]{4, 4, 4, 4, 4, waitScore});
        }
        SmartSawOutput outP1 = reg.getEvaluationService().executeCalculation(p1.id(), true, "Final 6 kriteria");
        assertEquals(activeUnits.size(), outP1.rankedDetails().size());
        assertEquals(6, outP1.rankedDetails().getFirst().criterionValues().size());
        assertEquals(activeUnits.get(0).code(), outP1.getTopRanked().unitCode());

        // Verifikasi ekspor PDF dinamis 6 kriteria (Benefit + Cost)
        Path pdf6Crit = tempDir.resolve("test_report_6_criteria.pdf");
        EvaluationPeriod lockedP1 = reg.getEvaluationService().findPeriodById(p1.id()).orElseThrow();
        reg.getPdfReportService().exportOfficialReport(appConfig, lockedP1, outP1, pdf6Crit);
        assertTrue(Files.isRegularFile(pdf6Crit));
        assertTrue(Files.size(pdf6Crit) > 5000);
        String pdf6Text = extractAllPdfText(pdf6Crit);
        assertTrue(pdf6Text.contains("Benefit dan Cost"));
        assertFalse(pdf6Text.contains("Kategori Mutu"));

        // Nonaktifkan C6 sesudah FINAL: snapshot 6 kriteria pada periode FINAL p1 tetap utuh
        boolean referenced = reg.getMasterDataService().toggleCriterionActive(c6.id(), false);
        assertTrue(referenced);
        assertEquals(6, reg.getEvaluationService().listPeriodWeights(p1.id()).size());
        SmartSawOutput archivedP1 = reg.getEvaluationService().loadStoredOutput(p1.id()).orElseThrow();
        assertEquals(6, archivedP1.weights().size());
        assertEquals(6, archivedP1.rankedDetails().getFirst().criterionValues().size());
        assertThrows(ValidationException.class,
                () -> com.grandwhiz.spk.service.AuthService.validatePasswordPair("Abc12345", null));

        // Periode p2 hanya memakai 5 kriteria aktif saat ini, lalu uji perbandingan antar periode FINAL (EV-05)
        EvaluationPeriod p2 = reg.getEvaluationService().createPeriod(
                TEST_PERIOD_D2, "Uji Iterasi 2 Periode 2",
                LocalDate.of(2027, 4, 1), LocalDate.of(2027, 6, 30));
        for (int i = 0; i < activeUnits.size(); i++) {
            int[] scores5 = (i == 1) ? new int[]{5, 5, 5, 5, 5} : new int[]{3, 4, 4, 4, 4};
            reg.getEvaluationService().saveManualRespondentScores(p2.id(), "R-IT2", activeUnits.get(i).id(), scores5);
        }
        reg.getEvaluationService().executeCalculation(p2.id(), true, "Final 5 kriteria");

        assertThrows(ValidationException.class,
                () -> reg.getEvaluationService().compareFinalPeriods(p1.id(), p1.id()));
        List<PeriodComparisonRow> cmp = reg.getEvaluationService().compareFinalPeriods(p1.id(), p2.id());
        assertEquals(activeUnits.size(), cmp.size());

        // Uji guard minimal 2 kriteria aktif: nonaktifkan C3..C5 -> harus ditolak saat tinggal 2 aktif
        ServqualCriterion c3 = reg.getMasterDataService().listActiveCriteria().stream().filter(c -> "C3".equals(c.code())).findFirst().orElseThrow();
        ServqualCriterion c4 = reg.getMasterDataService().listActiveCriteria().stream().filter(c -> "C4".equals(c.code())).findFirst().orElseThrow();
        ServqualCriterion c5 = reg.getMasterDataService().listActiveCriteria().stream().filter(c -> "C5".equals(c.code())).findFirst().orElseThrow();
        ServqualCriterion c2 = reg.getMasterDataService().listActiveCriteria().stream().filter(c -> "C2".equals(c.code())).findFirst().orElseThrow();
        reg.getMasterDataService().toggleCriterionActive(c3.id(), false);
        reg.getMasterDataService().toggleCriterionActive(c4.id(), false);
        reg.getMasterDataService().toggleCriterionActive(c5.id(), false);
        assertThrows(ValidationException.class, () -> reg.getMasterDataService().toggleCriterionActive(c2.id(), false));
        reg.getMasterDataService().toggleCriterionActive(c3.id(), true);
        reg.getMasterDataService().toggleCriterionActive(c4.id(), true);
        reg.getMasterDataService().toggleCriterionActive(c5.id(), true);

        // Uji smoke instansiasi MainShellPanel (tanpa JComboBox di topbar: EV-04) & seluruh panel Iterasi 2 pada ukuran minimum 1024x680 (EV-06)
        SwingUtilities.invokeAndWait(() -> {
            MainShellPanel shell = new MainShellPanel();
            try {
                shell.initializeSessionView();
                shell.setSize(1024, 680);
                shell.doLayout();

                Component rightArea = shell.getComponent(1);
                assertFalse(hasTopToolbarComboBox(rightArea), "Topbar MainShellPanel tidak boleh memiliki selektor periode (EV-04)");
                assertFalse(hasSouthFooter(rightArea), "MainShellPanel tidak boleh menampilkan footer bawah");

                Class<?>[] formClasses = {
                        DashboardPanel.class,
                        MasterUnitPanel.class,
                        MasterCriteriaPanel.class,
                        PeriodPanel.class,
                        SurveyInputPanel.class,
                        CalculationPanel.class,
                        PeriodComparisonPanel.class,
                        ReportExportPanel.class
                };
                for (Class<?> cls : formClasses) {
                    @SuppressWarnings("unchecked")
                    BaseForm form = FormRegistry.getForm((Class<? extends BaseForm>) cls);
                    form.formOpen();
                    form.setSize(792, 600);
                    form.doLayout();
                }

                DashboardPanel dash = (DashboardPanel) FormRegistry.getForm(DashboardPanel.class);
                List<String> dashTexts = collectAllLabelAndButtonTexts(dash);
                assertTrue(dashTexts.stream().anyMatch(t -> t.contains("Prioritas Aspek Perbaikan")));
                assertTrue(dashTexts.stream().anyMatch(t -> t.contains("Layanan Prioritas Perbaikan")));
                assertTrue(dashTexts.stream().anyMatch(t -> t.contains("Lihat Rincian Perhitungan")));
                assertFalse(dashTexts.stream().anyMatch(t -> t.contains("Prioritas Utama Perbaikan Layanan")));

                CalculationPanel calcPanel = (CalculationPanel) FormRegistry.getForm(CalculationPanel.class);
                List<String> calcHeaders = collectAllTableHeaders(calcPanel);
                assertFalse(calcHeaders.contains("Kategori Mutu"));
            } finally {
                shell.disposeShell();
            }
        });
    }

    private static String extractAllPdfText(Path pdfPath) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (PdfReader reader = new PdfReader(Files.readAllBytes(pdfPath))) {
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            for (int page = 1; page <= reader.getNumberOfPages(); page++) {
                sb.append(extractor.getTextFromPage(page)).append('\n');
            }
        }
        return sb.toString().replaceAll("\\s+", " ");
    }

    private static boolean hasSouthFooter(Component rightArea) {
        if (!(rightArea instanceof Container container) || !(container.getLayout() instanceof BorderLayout bl)) {
            return false;
        }
        return bl.getLayoutComponent(BorderLayout.SOUTH) != null;
    }

    private static List<String> collectAllLabelAndButtonTexts(Container root) {
        List<String> list = new ArrayList<>();
        for (Component c : root.getComponents()) {
            if (c instanceof JLabel l && l.getText() != null) {
                list.add(l.getText());
            } else if (c instanceof JButton b && b.getText() != null) {
                list.add(b.getText());
            } else if (c instanceof Container child) {
                list.addAll(collectAllLabelAndButtonTexts(child));
            }
        }
        return list;
    }

    private static List<String> collectAllTableHeaders(Container root) {
        List<String> list = new ArrayList<>();
        for (Component c : root.getComponents()) {
            if (c instanceof JTable table) {
                for (int i = 0; i < table.getColumnModel().getColumnCount(); i++) {
                    list.add(table.getColumnName(i));
                }
            } else if (c instanceof Container child) {
                list.addAll(collectAllTableHeaders(child));
            }
        }
        return list;
    }

    private static boolean hasTopToolbarComboBox(Component rightArea) {
        if (!(rightArea instanceof Container container)) {
            return false;
        }
        // Topbar berada sebagai komponen anak pertama (BorderLayout.NORTH) di rightArea
        Component northTopbar = container.getComponentCount() > 0 ? container.getComponent(0) : null;
        return containsComponentType(northTopbar, JComboBox.class);
    }

    private static boolean containsComponentType(Component root, Class<?> targetType) {
        if (root == null) {
            return false;
        }
        if (targetType.isInstance(root)) {
            return true;
        }
        if (root instanceof Container container) {
            for (Component child : container.getComponents()) {
                if (containsComponentType(child, targetType)) {
                    return true;
                }
            }
        }
        return false;
    }
}
