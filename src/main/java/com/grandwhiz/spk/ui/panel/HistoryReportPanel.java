package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.PeriodComparisonRow;
import com.grandwhiz.spk.model.SawCalculationDetail;
import com.grandwhiz.spk.model.SmartSawOutput;
import com.grandwhiz.spk.service.EvaluationService;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.component.TableStyleUtil;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.grandwhiz.spk.util.SessionContext;
import com.grandwhiz.spk.util.ValidationException;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;

/**
 * Layar 7: Perbandingan Hasil Antarperiode Selesai serta Pratinjau dan Ekspor Laporan PDF.
 */
public class HistoryReportPanel extends BaseForm {

    private final JComboBox<EvaluationPeriod> cmpPeriodOne = new JComboBox<>();
    private final JComboBox<EvaluationPeriod> cmpPeriodTwo = new JComboBox<>();
    private final DefaultTableModel compareModel = nonEditableModel(
            new Object[]{"Kode", "Unit Layanan", "Periode 1", "Periode 2", "Selisih"});
    private final JTable compareTable = new JTable(compareModel);
    private final JLabel lbCompareHint = new JLabel("");

    private final JLabel lbPdfPeriod = new JLabel("-");
    private final JLabel lbPdfBest = new JLabel("-");
    private final JLabel lbPdfWorst = new JLabel("-");
    private final JLabel lbWorkerStatus = new JLabel("Siap mencetak laporan PDF A4");
    private final JLabel lbPdfPath = new JLabel("Lokasi Penyimpanan Berkas PDF: ./reports");
    private final JButton btnPreviewPdf = new JButton("Pratinjau Laporan PDF");
    private final JButton btnExportPdf = new JButton("Ekspor Laporan PDF");

    private Path lastExportedPdf;

    public HistoryReportPanel() {
        setLayout(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[pref!]10[0, grow 56, fill]10[pref!]10[pref!]"));
        setBackground(ThemePalette.CANVAS);

        add(new PageHeaderPanel(
                "Perbandingan & Laporan Resmi (PDF)",
                "REPORT > Perbandingan & Laporan PDF",
                "report.svg"), "growx");
        add(buildTopCompare(), "grow, push");
        add(buildReportCard(), "grow, push");
        add(buildLocationStrip(), "growx");

        subscribeEvent(EventType.PERIOD_CHANGED, e -> loadData());
        subscribeEvent(EventType.CALCULATION_UPDATED, e -> loadData());
    }

    private JPanel buildTopCompare() {
        JPanel card = new JPanel(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[pref!]8[pref!]8[0, grow, fill]"));
        card.setMinimumSize(new Dimension(0, 0));
        card.setBackground(ThemePalette.SURFACE);
        card.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        card.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        JPanel cardHead = new JPanel(new MigLayout("fillx, insets 0", "[0, grow][pref!]", "[center]"));
        cardHead.setOpaque(false);
        JLabel lbCompareTitle = new JLabel("Perbandingan Hasil Antarperiode (Periode Selesai)");
        lbCompareTitle.setForeground(ThemePalette.ACCENT_NAVY);
        lbCompareTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 14");
        lbCompareHint.setForeground(ThemePalette.TEXT_SECONDARY);
        lbCompareHint.putClientProperty(FlatClientProperties.STYLE, "font:11");
        cardHead.add(lbCompareTitle, "wmin 0, growx");
        cardHead.add(lbCompareHint);

        JPanel filterRow = new JPanel(new MigLayout("fillx, novisualpadding, insets 0", "[pref!]8[0, grow]10[0, grow]10[pref!]", "[center]"));
        filterRow.setOpaque(false);
        JLabel lbF = new JLabel("Periode Pembanding:");
        lbF.setForeground(ThemePalette.TEXT_SECONDARY);
        lbF.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        cmpPeriodOne.setPreferredSize(new Dimension(180, 32));
        cmpPeriodTwo.setPreferredSize(new Dimension(180, 32));
        cmpPeriodOne.setMinimumSize(new Dimension(0, 32));
        cmpPeriodTwo.setMinimumSize(new Dimension(0, 32));
        JButton btnCompare = new JButton("Bandingkan");
        btnCompare.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8;margin:6,14,6,14");
        btnCompare.addActionListener(e -> runPeriodComparison());
        filterRow.add(lbF);
        filterRow.add(cmpPeriodOne, "wmin 0, growx");
        filterRow.add(cmpPeriodTwo, "wmin 0, growx");
        filterRow.add(btnCompare);

        TableStyleUtil.applyDefaultStyle(compareTable);
        compareTable.getColumnModel().getColumn(0).setPreferredWidth(68);
        compareTable.getColumnModel().getColumn(1).setPreferredWidth(240);
        compareTable.getColumnModel().getColumn(2).setPreferredWidth(150);
        compareTable.getColumnModel().getColumn(3).setPreferredWidth(150);
        compareTable.getColumnModel().getColumn(4).setPreferredWidth(110);
        JScrollPane spCmp = new JScrollPane(compareTable);
        TableStyleUtil.styleScrollPane(spCmp);

        card.add(cardHead, "wmin 0, growx");
        card.add(filterRow, "growx");
        card.add(spCmp, "grow, push");
        return card;
    }

    private JPanel buildReportCard() {
        JPanel card = new JPanel(new MigLayout("wrap, fillx, insets 14 16 14 16", "[180!][0, grow]", "[]10[]4[]4[]10[]12[]"));
        card.setMinimumSize(new Dimension(0, 0));
        card.setBackground(ThemePalette.SURFACE);
        card.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        card.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        JLabel lbTitle = new JLabel("Ringkasan Isi Laporan Resmi Manajemen (PDF)");
        lbTitle.setForeground(ThemePalette.ACCENT_NAVY);
        lbTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 14");
        card.add(lbTitle, "span 2, wmin 0, growx");

        card.add(bold("Periode Evaluasi:"), "");
        card.add(lbPdfPeriod, "wmin 0, growx");
        card.add(bold("Layanan Unggulan (#1):"), "");
        card.add(lbPdfBest, "wmin 0, growx");
        card.add(bold("Prioritas Perbaikan:"), "");
        card.add(lbPdfWorst, "wmin 0, growx");

        JLabel lbSpec = new JLabel("Muatan Dokumen PDF A4: Kop Resmi, Tabel Proporsi Bobot, Ringkasan Skor Unit, Perbandingan & Peringkat Akhir, Grafik, serta Tanda Tangan");
        lbSpec.setForeground(ThemePalette.TEXT_SECONDARY);
        lbSpec.putClientProperty(FlatClientProperties.STYLE, "font:12");
        card.add(lbSpec, "span 2, wmin 0, growx");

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

        JButton btnOpenFolder = new JButton("Buka Folder Laporan");
        btnOpenFolder.setIcon(SvgIconUtil.navy("folder.svg", 14));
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
        EvaluationService service = ServiceRegistry.getInstance().getEvaluationService();
        List<EvaluationPeriod> finals = service.listFinalPeriods();
        cmpPeriodOne.removeAllItems();
        cmpPeriodTwo.removeAllItems();
        for (EvaluationPeriod p : finals) {
            cmpPeriodOne.addItem(p);
            cmpPeriodTwo.addItem(p);
        }
        if (finals.size() >= 2) {
            cmpPeriodOne.setSelectedIndex(1);
            cmpPeriodTwo.setSelectedIndex(0);
            lbCompareHint.setText("");
            runPeriodComparison();
        } else if (finals.size() == 1) {
            cmpPeriodOne.setSelectedIndex(0);
            cmpPeriodTwo.setSelectedIndex(0);
            lbCompareHint.setText("Baru tersedia 1 periode selesai. Finalisasi periode lain untuk melihat selisih skor.");
            runPeriodComparison();
        } else {
            lbCompareHint.setText("Belum ada periode selesai (FINAL). Finalisasi minimal 2 periode pada menu Hasil Penilaian.");
            compareModel.setRowCount(0);
        }

        EvaluationPeriod active = SessionContext.getActivePeriod();
        Path reportDir = ServiceRegistry.getInstance().getAppConfig().getReportDirectory();
        lbPdfPath.setText("Lokasi Penyimpanan Berkas PDF: " + reportDir);

        if (active == null) {
            lbPdfPeriod.setText("-");
            lbPdfBest.setText("-");
            lbPdfWorst.setText("-");
            return;
        }
        lbPdfPeriod.setText(active.periodCode() + " - " + active.periodName() + " [" + active.status().getCode() + "]");

        Optional<SmartSawOutput> outOpt = service.loadStoredOutput(active.id());
        if (outOpt.isEmpty()) {
            lbPdfBest.setText("Belum ada hasil penilaian pada periode aktif");
            lbPdfWorst.setText("-");
            return;
        }
        SmartSawOutput out = outOpt.get();
        SawCalculationDetail top = out.getTopRanked();
        SawCalculationDetail bottom = out.getBottomRanked();
        if (top != null) {
            lbPdfBest.setText("#1 " + top.unitCode() + " - " + top.unitNameSnapshot()
                    + " (Skor Akhir = " + NumberFormatUtil.formatDecimal4(top.preferenceScore())
                    + ", Kategori: " + top.qualityCategory() + ")");
        }
        if (bottom != null) {
            lbPdfWorst.setText("#" + bottom.rankPosition() + " " + bottom.unitCode() + " - " + bottom.unitNameSnapshot()
                    + " (Aspek Terlemah: " + bottom.weakestCriteriaCode() + ")");
        }
    }

    private void runPeriodComparison() {
        if (!(cmpPeriodOne.getSelectedItem() instanceof EvaluationPeriod p1)
                || !(cmpPeriodTwo.getSelectedItem() instanceof EvaluationPeriod p2)) {
            compareModel.setRowCount(0);
            return;
        }
        try {
            List<PeriodComparisonRow> rows = ServiceRegistry.getInstance()
                    .getEvaluationService().compareFinalPeriods(p1.id(), p2.id());
            compareModel.setRowCount(0);
            for (PeriodComparisonRow r : rows) {
                String c1 = r.firstScore() != null
                        ? NumberFormatUtil.formatDecimal4(r.firstScore()) + " (#" + r.firstRank() + ")"
                        : "-";
                String c2 = r.secondScore() != null
                        ? NumberFormatUtil.formatDecimal4(r.secondScore()) + " (#" + r.secondRank() + ")"
                        : "-";
                String delta = r.deltaScore() != null
                        ? (r.deltaScore() >= 0 ? "+" : "") + NumberFormatUtil.formatDecimal4(r.deltaScore())
                        : "-";
                compareModel.addRow(new Object[]{r.unitCode(), r.unitName(), c1, c2, delta});
            }
        } catch (ValidationException ignored) {
            compareModel.setRowCount(0);
        }
    }

    private void generatePdf(boolean openAfter, boolean chooseCustomPath) {
        EvaluationPeriod active = SessionContext.getActivePeriod();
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
            chosenPath = chooser.getSelectedFile().toPath();
            if (!chosenPath.getFileName().toString().toLowerCase().endsWith(".pdf")) {
                chosenPath = Path.of(chosenPath.toString() + ".pdf");
            }
        } else {
            chosenPath = reportDir.resolve("_pratinjau_" + defaultName);
        }

        btnPreviewPdf.setEnabled(false);
        btnExportPdf.setEnabled(false);
        lbWorkerStatus.setText("Sedang membangkitkan dokumen PDF...");
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        Path target = chosenPath;
        SmartSawOutput output = outOpt.get();
        new SwingWorker<Path, Void>() {
            private Exception error;

            @Override
            protected Path doInBackground() {
                try {
                    return ServiceRegistry.getInstance().getPdfReportService().exportOfficialReport(
                            ServiceRegistry.getInstance().getAppConfig(), active, output, target);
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
                    lbWorkerStatus.setText("Pembuatan laporan PDF gagal");
                    AlertUtils.toastError(HistoryReportPanel.this, error.getMessage());
                    return;
                }
                lastExportedPdf = target;
                lbPdfPath.setText("Lokasi Penyimpanan Berkas PDF: " + target.toAbsolutePath());
                lbWorkerStatus.setText("Laporan PDF berhasil dibuat: " + target.getFileName());
                AlertUtils.toastSuccess(HistoryReportPanel.this, "PDF disimpan ke " + target.getFileName());
                if (openAfter && Desktop.isDesktopSupported()) {
                    try {
                        Desktop.getDesktop().open(target.toFile());
                    } catch (Exception ignored) {
                    }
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

    private static JLabel bold(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(ThemePalette.TEXT_PRIMARY);
        l.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        return l;
    }

    private static DefaultTableModel nonEditableModel(Object[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}
