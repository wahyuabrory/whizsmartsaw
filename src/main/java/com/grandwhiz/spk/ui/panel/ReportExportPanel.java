package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.PeriodWeight;
import com.grandwhiz.spk.model.SawCalculationDetail;
import com.grandwhiz.spk.model.SmartSawOutput;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.ContextualPeriodBar;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.NumberFormatUtil;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import net.miginfocom.swing.MigLayout;

/**
 * Halaman mandiri REPORT > Laporan Resmi (PDF) (Iterasi 2: EV-02, EV-04, EV-05, EV-06).
 * Menampilkan pemilih periode kontekstual, ringkasan kriteria aktif Benefit/Cost, serta aksi ekspor PDF A4.
 */
public class ReportExportPanel extends BaseForm {

    private final ContextualPeriodBar periodBar = new ContextualPeriodBar("Periode Laporan:", this::loadData);

    private final JLabel lbPdfPeriod = new JLabel("-");
    private final JLabel lbPdfCriteria = new JLabel("-");
    private final JLabel lbPdfBest = new JLabel("-");
    private final JLabel lbPdfWorst = new JLabel("-");
    private final JLabel lbWorkerStatus = new JLabel("Siap mengekspor laporan PDF A4");
    private final JLabel lbPdfPath = new JLabel("Lokasi Default Output PDF: Folder Downloads Pengguna");

    private final JButton btnPreviewPdf = new JButton("Pratinjau Laporan PDF");
    private final JButton btnExportPdf = new JButton("Ekspor Laporan PDF");

    private Path lastExportedPdf;

    public ReportExportPanel() {
        setLayout(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[pref!]10[pref!]10[0, grow, fill]10[pref!]"));
        setBackground(ThemePalette.CANVAS);

        add(new PageHeaderPanel(
                "Laporan Evaluasi Resmi Manajemen (PDF)",
                "REPORT > Laporan Resmi (PDF)",
                "pdf.svg"), "growx");
        add(buildPeriodSelectorCard(), "growx");
        add(buildReportCard(), "grow, push");
        add(buildLocationStrip(), "growx");

        subscribeEvent(EventType.PERIOD_CHANGED, e -> loadData());
        subscribeEvent(EventType.CALCULATION_UPDATED, e -> loadData());
        subscribeEvent(EventType.CRITERIA_UPDATED, e -> loadData());
    }

    private JPanel buildPeriodSelectorCard() {
        JPanel card = new JPanel(new MigLayout("fillx, insets 10 16 10 16", "[0, grow][pref!]", "[center]"));
        card.setMinimumSize(new Dimension(0, 0));
        card.setBackground(ThemePalette.SURFACE);
        card.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        card.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        JLabel lbTag = new JLabel("Format Standar A4 Resmi");
        lbTag.setOpaque(true);
        lbTag.setBackground(ThemePalette.BLUE_SUBTLE_BG);
        lbTag.setForeground(ThemePalette.ACCENT_NAVY);
        lbTag.putClientProperty(FlatClientProperties.STYLE, "font:bold 11;arc:8");
        lbTag.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemePalette.BORDER_STRONG, 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));

        card.add(periodBar, "wmin 0, growx");
        card.add(lbTag);
        return card;
    }

    private JPanel buildReportCard() {
        JPanel card = new JPanel(new MigLayout("wrap, fill, insets 16 18 16 18", "[170!][0, grow]", "[]10[]6[]6[]6[]12[0, grow]12[]"));
        card.setMinimumSize(new Dimension(0, 0));
        card.setBackground(ThemePalette.SURFACE);
        card.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        card.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        JLabel lbTitle = new JLabel("Ringkasan Laporan Evaluasi Resmi Manajemen (Format A4 PDF)");
        lbTitle.setForeground(ThemePalette.ACCENT_NAVY);
        lbTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 14");
        card.add(lbTitle, "span 2, wmin 0, growx");

        card.add(bold("Periode Terpilih:"), "");
        card.add(lbPdfPeriod, "wmin 0, growx");
        card.add(bold("Kriteria Aktif Laporan:"), "");
        card.add(lbPdfCriteria, "wmin 0, growx");
        card.add(bold("Layanan Unggulan (#1):"), "");
        card.add(lbPdfBest, "wmin 0, growx");
        card.add(bold("Prioritas Perbaikan:"), "");
        card.add(lbPdfWorst, "wmin 0, growx");

        JPanel specBox = new JPanel(new MigLayout("wrap, fillx, insets 12 16 12 16", "[0, grow, fill]", "[]8[]4[]4[]4[]"));
        specBox.setBackground(ThemePalette.SURFACE_SUBTLE);
        specBox.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        JLabel lbSpecHead = new JLabel("Daftar Muatan Dokumen Laporan PDF A4:");
        lbSpecHead.setForeground(ThemePalette.ACCENT_NAVY);
        lbSpecHead.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        specBox.add(lbSpecHead, "wmin 0, growx");
        specBox.add(muted("1. Kop Grand Whiz Poins Simatupang, Metadata Dokumen, & Ringkasan Eksekutif"), "wmin 0, growx");
        specBox.add(muted("2. Ruang Lingkup & Metodologi Evaluasi Integrasi SMART-SAW"), "wmin 0, growx");
        specBox.add(muted("3. Rekapitulasi Tabel 3.1-3.3 (Bobot, Rata-rata Dimensi, Normalisasi & Peringkat) + Grafik"), "wmin 0, growx");
        specBox.add(muted("4. Analisis Evaluatif 3 Aspek, Tabel Rencana Tindak Lanjut (Action Plan), & Pengesahan"), "wmin 0, growx");
        card.add(specBox, "span 2, grow, push");

        JPanel btnRow = new JPanel(new MigLayout("fillx, novisualpadding, insets 0", "[pref!]8[pref!]8[pref!][0, grow]", "[center]"));
        btnRow.setOpaque(false);

        btnPreviewPdf.setIcon(SvgIconUtil.navy("preview.svg", 14));
        btnPreviewPdf.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8;margin:7,14,7,14");
        btnPreviewPdf.addActionListener(e -> generatePdf(true, false));

        btnExportPdf.setIcon(SvgIconUtil.white("pdf.svg", 14));
        btnExportPdf.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:8;borderWidth:0;margin:7,16,7,16");
        btnExportPdf.addActionListener(e -> generatePdf(true, true));

        JButton btnOpenFolder = new JButton("Buka Folder Laporan", SvgIconUtil.navy("folder.svg", 14));
        btnOpenFolder.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8;margin:7,14,7,14");
        btnOpenFolder.addActionListener(e -> openReportDirectory());

        lbWorkerStatus.setForeground(ThemePalette.TEXT_SECONDARY);
        lbWorkerStatus.putClientProperty(FlatClientProperties.STYLE, "font:11");

        btnRow.add(btnPreviewPdf);
        btnRow.add(btnExportPdf);
        btnRow.add(btnOpenFolder);
        btnRow.add(lbWorkerStatus, "wmin 0, align right");
        card.add(btnRow, "span 2, growx");
        return card;
    }

    private JPanel buildLocationStrip() {
        JPanel strip = new JPanel(new MigLayout("fillx, insets 8 14 8 14", "[0, grow]", "[center]"));
        strip.setMinimumSize(new Dimension(0, 0));
        strip.setBackground(ThemePalette.SURFACE);
        strip.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        strip.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));
        lbPdfPath.setForeground(ThemePalette.TEXT_SECONDARY);
        lbPdfPath.putClientProperty(FlatClientProperties.STYLE, "font:11");
        strip.add(lbPdfPath, "wmin 0, growx");
        return strip;
    }

    @Override
    public void formOpen() {
        loadData();
    }

    private void loadData() {
        EvaluationPeriod active = periodBar.reloadAndSyncSelection();
        Path reportDir = ServiceRegistry.getInstance().getAppConfig().getReportDirectory();
        lbPdfPath.setText("Lokasi Berkas Output PDF: " + reportDir);

        if (active == null) {
            lbPdfPeriod.setText("-");
            lbPdfCriteria.setText("-");
            lbPdfBest.setText("-");
            lbPdfWorst.setText("-");
            btnPreviewPdf.setEnabled(false);
            btnExportPdf.setEnabled(false);
            return;
        }

        lbPdfPeriod.setText(active.periodCode() + " - " + active.periodName() + " [" + active.status().getCode() + "]");
        Optional<SmartSawOutput> outOpt = ServiceRegistry.getInstance()
                .getEvaluationService().loadStoredOutput(active.id());
        if (outOpt.isEmpty()) {
            lbPdfCriteria.setText("-");
            lbPdfBest.setText("Belum ada hasil penilaian tersimpan pada periode ini");
            lbPdfWorst.setText("-");
            btnPreviewPdf.setEnabled(false);
            btnExportPdf.setEnabled(false);
            return;
        }

        SmartSawOutput out = outOpt.get();
        String critText = out.weights().stream()
                .map(w -> w.criteriaCode() + " [" + w.getAttributeLabel() + ": " + NumberFormatUtil.formatDecimal4(w.normalizedWeight()) + "]")
                .collect(Collectors.joining(", "));
        lbPdfCriteria.setText("<html>" + critText + "</html>");

        btnPreviewPdf.setEnabled(true);
        btnExportPdf.setEnabled(true);

        SawCalculationDetail top = out.getTopRanked();
        SawCalculationDetail bottom = out.getBottomRanked();
        if (top != null) {
            lbPdfBest.setText("#1 " + top.unitCode() + " - " + top.unitNameSnapshot()
                    + " (Skor Akhir = " + NumberFormatUtil.formatDecimal4(top.preferenceScore()) + ")");
        }
        if (bottom != null) {
            lbPdfWorst.setText("#" + bottom.rankPosition() + " " + bottom.unitCode() + " - " + bottom.unitNameSnapshot()
                    + " (Aspek Terlemah: " + bottom.weakestCriteriaCode() + ")");
        }
    }

    private void generatePdf(boolean openAfter, boolean chooseCustomPath) {
        EvaluationPeriod active = periodBar.getSelectedPeriod();
        if (active == null) {
            AlertUtils.toastWarning(this, "Pilih periode evaluasi terlebih dahulu.");
            return;
        }
        Optional<SmartSawOutput> outOpt = ServiceRegistry.getInstance()
                .getEvaluationService().loadStoredOutput(active.id());
        if (outOpt.isEmpty()) {
            AlertUtils.toastWarning(this, "Periode " + active.periodCode() + " belum memiliki hasil penilaian.");
            return;
        }

        Path reportDir = ServiceRegistry.getInstance().getAppConfig().getReportDirectory();
        String defaultName = "Laporan_SPK_" + active.periodCode().replaceAll("[^A-Za-z0-9_-]", "_") + ".pdf";
        Path chosenPath;
        if (chooseCustomPath) {
            JFileChooser chooser = new JFileChooser(reportDir.toFile());
            chooser.setSelectedFile(reportDir.resolve(defaultName).toFile());
            chooser.setFileFilter(new FileNameExtensionFilter("PDF Document (*.pdf)", "pdf"));
            if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
                return;
            }
            Path p = chooser.getSelectedFile().toPath();
            chosenPath = p.getFileName().toString().toLowerCase().endsWith(".pdf") ? p : Path.of(p + ".pdf");
        } else {
            chosenPath = reportDir.resolve("pratinjau_" + defaultName);
        }

        btnPreviewPdf.setEnabled(false);
        btnExportPdf.setEnabled(false);
        lbWorkerStatus.setText("Menyusun PDF di latar belakang...");
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        SmartSawOutput out = outOpt.get();
        new SwingWorker<Path, Void>() {
            private Exception error;

            @Override
            protected Path doInBackground() {
                try {
                    return ServiceRegistry.getInstance().getPdfReportService().exportOfficialReport(
                            ServiceRegistry.getInstance().getAppConfig(),
                            active,
                            out,
                            chosenPath);
                } catch (Exception ex) {
                    error = ex;
                    return null;
                }
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                btnPreviewPdf.setEnabled(true);
                btnExportPdf.setEnabled(true);
                if (error != null) {
                    lbWorkerStatus.setText("Ekspor PDF gagal");
                    AlertUtils.toastError(ReportExportPanel.this, error.getMessage());
                    return;
                }
                try {
                    lastExportedPdf = get();
                    lbPdfPath.setText("Lokasi Berkas Output PDF Terakhir: " + lastExportedPdf);
                    lbWorkerStatus.setText("PDF siap (" + lastExportedPdf.getFileName() + ")");
                    AlertUtils.toastSuccess(ReportExportPanel.this,
                            "Laporan PDF berhasil dibuat: " + lastExportedPdf.getFileName());
                    if (openAfter && Desktop.isDesktopSupported()) {
                        Desktop.getDesktop().open(lastExportedPdf.toFile());
                    }
                } catch (Exception ex) {
                    AlertUtils.toastError(ReportExportPanel.this,
                            "PDF tersimpan tetapi gagal dibuka otomatis: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void openReportDirectory() {
        try {
            Path dir = lastExportedPdf != null && lastExportedPdf.getParent() != null
                    ? lastExportedPdf.getParent()
                    : ServiceRegistry.getInstance().getAppConfig().getReportDirectory();
            Files.createDirectories(dir);
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(dir.toFile());
            }
        } catch (Exception ex) {
            AlertUtils.toastError(this, "Gagal membuka folder laporan: " + ex.getMessage());
        }
    }

    private static JLabel bold(String t) {
        JLabel l = new JLabel(t);
        l.setForeground(ThemePalette.TEXT_PRIMARY);
        l.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        return l;
    }

    private static JLabel muted(String t) {
        JLabel l = new JLabel(t);
        l.setForeground(ThemePalette.TEXT_SECONDARY);
        l.putClientProperty(FlatClientProperties.STYLE, "font:12");
        return l;
    }
}
