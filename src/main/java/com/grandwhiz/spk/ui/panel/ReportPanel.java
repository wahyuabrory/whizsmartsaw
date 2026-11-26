package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.AppConfig;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.Role;
import com.grandwhiz.spk.model.SmartSawCalculationOutput;
import com.grandwhiz.spk.model.SmartSawCalculationOutput.RankedAlternativeRow;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.EmptyStatePanel;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.grandwhiz.spk.util.SessionContext;
import java.awt.CardLayout;
import java.awt.Cursor;
import java.awt.Desktop;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import net.miginfocom.swing.MigLayout;
import raven.modal.Toast;

/**
 * Halaman pratinjau ringkasan laporan dan ekspor resmi berformat PDF via OpenPDF (F7, FR-10).
 */
public class ReportPanel extends BaseForm {

    private static final String CARD_READY = "READY";
    private static final String CARD_EMPTY = "EMPTY";

    private CardLayout contentLayout;
    private JPanel bodyContainer;
    private EmptyStatePanel emptyStatePanel;

    private JLabel lbPeriodSummary;
    private JLabel lbTopSummary;
    private JLabel lbPrioritySummary;
    private JLabel lbLastExport;
    private JButton btnExportPdf;
    private JButton btnOpenPdf;
    private JButton btnOpenFolder;

    private EvaluationPeriod currentPeriod;
    private SmartSawCalculationOutput currentOutput;
    private Path lastExportedPdf;

    public ReportPanel() {
        init();
        subscribeEvent(EventType.PERIOD_CHANGED, e -> loadData());
        subscribeEvent(EventType.CALCULATION_UPDATED, e -> loadData());
    }

    @Override
    public void formOpen() {
        super.formOpen();
        loadData();
    }

    private void init() {
        setBackground(ThemePalette.CANVAS);
        setLayout(new MigLayout("fillx, wrap, insets 14 18 18 18", "[fill]", "[]12[grow,fill]"));

        add(new PageHeaderPanel("pdf.svg", "Laporan Evaluasi Resmi (PDF)", "REPORT > Laporan PDF"));

        contentLayout = new CardLayout();
        bodyContainer = new JPanel(contentLayout);
        bodyContainer.setOpaque(false);

        emptyStatePanel = new EmptyStatePanel(
                "pdf.svg",
                "Belum Ada Data Laporan untuk Periode Ini",
                "Laporan PDF dapat dicetak setelah skor kepuasan dimasukkan dan perhitungan SMART-SAW dijalankan.",
                "Input Skor & Hitung",
                () -> NavigationManager.navigateTo(InputScoresPanel.class));

        bodyContainer.add(createReportCard(), CARD_READY);
        bodyContainer.add(emptyStatePanel, CARD_EMPTY);
        add(bodyContainer, "grow");
    }

    private JPanel createReportCard() {
        JPanel wrapper = new JPanel(new MigLayout("fillx, wrap, insets 0", "[grow,fill]", "[]14[]"));
        wrapper.setOpaque(false);

        JPanel summaryCard = new JPanel(new MigLayout("fillx, wrap, insets 20 24 20 24", "[190!][grow,fill]", "[]12[]8[]8[]12[]14[]"));
        summaryCard.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        JLabel lbCardTitle = new JLabel("Ringkasan Isi Laporan Resmi Manajemen");
        lbCardTitle.setForeground(ThemePalette.ACCENT_NAVY);
        lbCardTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 15");

        lbPeriodSummary = new JLabel("-");
        lbTopSummary = new JLabel("-");
        lbPrioritySummary = new JLabel("-");

        JTextArea txtContents = new JTextArea(
                "Dokumen PDF ukuran A4 yang dihasilkan memuat bagian lengkap untuk pelaporan manajemen dan verifikasi akademik:\n"
                        + "1. Kop resmi Hotel Grand Whiz Poins Simatupang (Intiwhiz Hospitality Management) & identitas periode.\n"
                        + "2. Tabel Pembobotan Kriteria SERVQUAL (Metode SMART: wj dan Wj).\n"
                        + "3. Tabel Matriks Keputusan (X) dan Normalisasi Proporsional SAW (R).\n"
                        + "4. Tabel Nilai Preferensi Akhir (Vi), Peringkat Layanan, Status Evaluasi, dan Dimensi Terlemah.\n"
                        + "5. Grafik batang horizontal perbandingan skor + Kotak Rekomendasi Prioritas Utama Perbaikan.\n"
                        + "6. Kolom tanda tangan pengesahan Staf Quality Assurance (Admin) & Manajemen Hotel.");
        txtContents.setEditable(false);
        txtContents.setOpaque(false);
        txtContents.setLineWrap(true);
        txtContents.setWrapStyleWord(true);
        txtContents.setForeground(ThemePalette.TEXT_SECONDARY);
        txtContents.putClientProperty(FlatClientProperties.STYLE, "font:12");
        txtContents.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 1, 0, ThemePalette.BORDER),
                BorderFactory.createEmptyBorder(10, 0, 10, 0)));

        JPanel actions = new JPanel(new MigLayout("insets 0, gapx 10", "[][][][]push", "[]"));
        actions.setOpaque(false);

        btnExportPdf = new JButton("Ekspor Laporan PDF", SvgIconUtil.icon("pdf.svg", 0.45f));
        btnExportPdf.putClientProperty(FlatClientProperties.STYLE, "background:@accentColor;foreground:rgb(255,255,255);font:bold 13");
        btnExportPdf.addActionListener(e -> exportPdf());

        btnOpenPdf = new JButton("Buka Berkas PDF", SvgIconUtil.icon("preview.svg", 0.45f));
        btnOpenPdf.setEnabled(false);
        btnOpenPdf.addActionListener(e -> openLastPdf());

        btnOpenFolder = new JButton("Buka Folder Laporan");
        btnOpenFolder.addActionListener(e -> openReportsFolder());

        lbLastExport = new JLabel("Folder default: " + AppConfig.getReportsDir().toAbsolutePath().normalize());
        lbLastExport.setForeground(ThemePalette.TEXT_MUTED);
        lbLastExport.putClientProperty(FlatClientProperties.STYLE, "font:12");

        actions.add(btnExportPdf, "h 36!");
        actions.add(btnOpenPdf, "h 36!");
        actions.add(btnOpenFolder, "h 36!");

        summaryCard.add(lbCardTitle, "span 2");
        summaryCard.add(boldLabel("Periode Evaluasi:"));
        summaryCard.add(lbPeriodSummary);
        summaryCard.add(boldLabel("Layanan Unggulan (#1):"));
        summaryCard.add(lbTopSummary);
        summaryCard.add(boldLabel("Prioritas Utama Perbaikan:"));
        summaryCard.add(lbPrioritySummary);
        summaryCard.add(txtContents, "span 2, growx");
        summaryCard.add(actions, "span 2, growx");

        JPanel footerInfoCard = new JPanel(new MigLayout("fillx, insets 12 18 12 18", "[grow,fill]", "[]"));
        footerInfoCard.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");
        footerInfoCard.add(lbLastExport);

        wrapper.add(summaryCard, "growx");
        wrapper.add(footerInfoCard, "growx");
        return wrapper;
    }

    private JLabel boldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(ThemePalette.TEXT_SECONDARY);
        label.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        return label;
    }

    private void loadData() {
        User currentUser = SessionContext.getCurrentUser();
        boolean isAdmin = currentUser != null && currentUser.getRole() == Role.ADMIN;
        emptyStatePanel.setActionVisible(isAdmin);

        currentPeriod = SessionContext.getActivePeriod();
        if (currentPeriod == null) {
            currentOutput = null;
            contentLayout.show(bodyContainer, CARD_EMPTY);
            return;
        }

        Optional<SmartSawCalculationOutput> optOutput =
                ServiceRegistry.get().evaluationService().loadSavedCalculationOutput(currentPeriod.getId());
        if (optOutput.isEmpty()) {
            currentOutput = null;
            contentLayout.show(bodyContainer, CARD_EMPTY);
            return;
        }

        currentOutput = optOutput.get();
        List<RankedAlternativeRow> ranked = currentOutput.getRankedAlternatives();
        RankedAlternativeRow top = ranked.get(0);
        RankedAlternativeRow bottom = ranked.get(ranked.size() - 1);

        lbPeriodSummary.setText(currentPeriod.getDisplayLabel()
                + " (" + currentPeriod.getStartDate() + " s.d. " + currentPeriod.getEndDate() + ")");
        lbTopSummary.setForeground(ThemePalette.RANK_EXCELLENT_FG);
        lbTopSummary.setText(top.getAlternative().getCode() + " — " + top.getAlternative().getName()
                + " (Vi = " + NumberFormatUtil.formatDecimal4(top.getPreferenceScore()) + ")");
        lbPrioritySummary.setForeground(ThemePalette.RANK_PRIORITY_FG);
        lbPrioritySummary.setText(bottom.getAlternative().getCode() + " — " + bottom.getAlternative().getName()
                + " (Vi = " + NumberFormatUtil.formatDecimal4(bottom.getPreferenceScore())
                + ", Terlemah: " + bottom.getWeakestCriterionCode() + ")");

        contentLayout.show(bodyContainer, CARD_READY);
    }

    private void exportPdf() {
        if (currentPeriod == null || currentOutput == null) {
            return;
        }
        AppConfig.ensureRuntimeDirectories();
        var pdfService = ServiceRegistry.get().pdfReportService();
        Path defaultDir = AppConfig.getReportsDir().toAbsolutePath().normalize();

        JFileChooser chooser = new JFileChooser(defaultDir.toFile());
        chooser.setDialogTitle("Simpan Laporan Evaluasi PDF");
        chooser.setSelectedFile(defaultDir.resolve(pdfService.buildDefaultFileName(currentPeriod)).toFile());
        chooser.setFileFilter(new FileNameExtensionFilter("Dokumen PDF (*.pdf)", "pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File chosen = chooser.getSelectedFile();
        Path targetPath = chosen.getName().toLowerCase().endsWith(".pdf")
                ? chosen.toPath()
                : Path.of(chosen.getAbsolutePath() + ".pdf");

        btnExportPdf.setEnabled(false);
        btnExportPdf.setText("Memproses PDF...");
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        User printedBy = SessionContext.getCurrentUser();
        EvaluationPeriod periodSnapshot = currentPeriod;
        SmartSawCalculationOutput outputSnapshot = currentOutput;

        SwingWorker<Path, Void> worker = new SwingWorker<>() {
            @Override
            protected Path doInBackground() {
                return pdfService.exportEvaluationReport(periodSnapshot, outputSnapshot, printedBy, targetPath);
            }

            @Override
            protected void done() {
                btnExportPdf.setEnabled(true);
                btnExportPdf.setText("Ekspor Laporan PDF");
                setCursor(Cursor.getDefaultCursor());
                try {
                    lastExportedPdf = get();
                    btnOpenPdf.setEnabled(true);
                    lbLastExport.setForeground(ThemePalette.RANK_EXCELLENT_FG);
                    lbLastExport.setText("Terakhir diekspor: " + lastExportedPdf);
                    Toast.show(ReportPanel.this, Toast.Type.SUCCESS,
                            "Laporan PDF berhasil disimpan: " + lastExportedPdf.getFileName(),
                            AlertUtils.getOptionAlert());
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    Toast.show(ReportPanel.this, Toast.Type.ERROR,
                            cause.getMessage(), AlertUtils.getOptionAlert());
                }
            }
        };
        worker.execute();
    }

    private void openLastPdf() {
        if (lastExportedPdf == null || !Files.exists(lastExportedPdf)) {
            Toast.show(this, Toast.Type.WARNING, "Berkas PDF belum tersedia.", AlertUtils.getOptionAlert());
            return;
        }
        try {
            Desktop.getDesktop().open(lastExportedPdf.toFile());
        } catch (Exception ex) {
            Toast.show(this, Toast.Type.ERROR, "Gagal membuka PDF: " + ex.getMessage(), AlertUtils.getOptionAlert());
        }
    }

    private void openReportsFolder() {
        try {
            AppConfig.ensureRuntimeDirectories();
            Path dir = lastExportedPdf != null && lastExportedPdf.getParent() != null
                    ? lastExportedPdf.getParent()
                    : AppConfig.getReportsDir().toAbsolutePath().normalize();
            Desktop.getDesktop().open(dir.toFile());
        } catch (Exception ex) {
            Toast.show(this, Toast.Type.ERROR, "Gagal membuka folder: " + ex.getMessage(), AlertUtils.getOptionAlert());
        }
    }
}
