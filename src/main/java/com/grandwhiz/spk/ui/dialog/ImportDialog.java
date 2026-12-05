package com.grandwhiz.spk.ui.dialog;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.ImportPreviewResult;
import com.grandwhiz.spk.model.ImportRowEntry;
import com.grandwhiz.spk.model.ServiceUnit;
import com.grandwhiz.spk.model.ServqualCriterion;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.FormInputUtil;
import com.grandwhiz.spk.ui.component.RoundedAccentBorder;
import com.grandwhiz.spk.ui.component.RoundedStyleUtil;
import com.grandwhiz.spk.ui.component.StatusBadgeRenderer;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.component.TableStyleUtil;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import java.awt.Cursor;
import java.awt.Dimension;
import java.nio.file.Path;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;

/**
 * Dialog Impor Berkas Kuesioner (.csv / .xlsx) Iterasi 2 (EV-02, EV-07, EV-08):
 * menyesuaikan kolom kriteria aktif dinamis, header tabel selaras, serta urutan fokus Tab teratur.
 */
public class ImportDialog extends JPanel {

    private final EvaluationPeriod period;
    private final Runnable onApplied;

    private final JLabel lbSelectedFile = new JLabel("Belum ada berkas dipilih...");
    private final JProgressBar progressBar = new JProgressBar(0, 100);
    private final JLabel lbPercent = new JLabel("0%");
    private final DefaultTableModel previewModel = new DefaultTableModel(
            new Object[]{"Baris", "Kode Resp.", "Unit", "Skor Kriteria Aktif", "Status Validasi"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable previewTable = new JTable(previewModel);

    private final JPanel errorBox = new JPanel(new MigLayout("wrap, fillx, insets 10 12 10 12", "[grow]", "[]6[95!]6[]"));
    private final JTextArea txtErrors = new JTextArea();
    private final JButton btnApply = new JButton("Terapkan Data Valid");

    private ImportPreviewResult latestPreview;

    public ImportDialog(EvaluationPeriod period, Runnable onApplied) {
        this.period = period;
        this.onApplied = onApplied;
        setLayout(new MigLayout("wrap, fillx, insets 12 22 14 22, width 700", "[grow]", "[pref!]8[pref!]8[220!]10[pref!]12[pref!]"));
        setBackground(ThemePalette.SURFACE);

        JPanel top = new JPanel(new MigLayout("fillx, insets 0", "[pref!]8[pref!]10[grow]", "[center]"));
        top.setOpaque(false);
        JButton btnBrowse = new JButton("Pilih Berkas (.csv/.xlsx)...", SvgIconUtil.white("upload.svg", 14));
        btnBrowse.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:10;borderWidth:0");
        btnBrowse.addActionListener(e -> chooseAndParseFile());

        JButton btnSample = new JButton("Unduh Templat", SvgIconUtil.navy("download.svg", 14));
        btnSample.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:10");
        btnSample.addActionListener(e -> saveXlsxTemplate());

        lbSelectedFile.setForeground(ThemePalette.TEXT_SECONDARY);
        lbSelectedFile.putClientProperty(FlatClientProperties.STYLE, "font:12");
        top.add(btnBrowse);
        top.add(btnSample);
        top.add(lbSelectedFile, "growx");

        JPanel progPanel = new JPanel(new MigLayout("fillx, insets 0", "[pref!]8[grow]8[42!, right]", "[center]"));
        progPanel.setOpaque(false);
        JLabel lbProg = new JLabel("Progres Validasi:");
        lbProg.setForeground(ThemePalette.TEXT_SECONDARY);
        lbProg.putClientProperty(FlatClientProperties.STYLE, "font:bold 11");
        progressBar.setPreferredSize(new Dimension(0, 14));
        progressBar.setForeground(ThemePalette.ACCENT_NAVY);
        lbPercent.setForeground(ThemePalette.ACCENT_NAVY);
        lbPercent.putClientProperty(FlatClientProperties.STYLE, "font:bold 11");
        progPanel.add(lbProg);
        progPanel.add(progressBar, "growx");
        progPanel.add(lbPercent);

        TableStyleUtil.applyDefaultStyle(previewTable);
        previewTable.getColumnModel().getColumn(0).setPreferredWidth(56);
        previewTable.getColumnModel().getColumn(1).setPreferredWidth(90);
        previewTable.getColumnModel().getColumn(2).setPreferredWidth(64);
        previewTable.getColumnModel().getColumn(3).setPreferredWidth(185);
        previewTable.getColumnModel().getColumn(4).setPreferredWidth(120);
        previewTable.getColumnModel().getColumn(4).setCellRenderer(new StatusBadgeRenderer());
        TableStyleUtil.setColumnAlignment(previewTable, SwingConstants.CENTER, 0, 1, 2, 3);
        JScrollPane spTable = new JScrollPane(previewTable);
        TableStyleUtil.styleScrollPane(spTable);

        errorBox.setBackground(ThemePalette.BLUE_SUBTLE_BG);
        errorBox.putClientProperty(FlatClientProperties.STYLE,
                "arc:" + RoundedStyleUtil.ARC_SUB_CARD + ";background:#EFF6FF");
        errorBox.setBorder(new RoundedAccentBorder());
        JLabel lbErrHead = new JLabel("Ringkasan Validasi Impor (Seluruh Baris Dibatalkan)");
        lbErrHead.setIcon(SvgIconUtil.navy("attention.svg", 15));
        lbErrHead.setForeground(ThemePalette.ACCENT_NAVY);
        lbErrHead.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");

        txtErrors.setEditable(false);
        txtErrors.setBackground(ThemePalette.SURFACE);
        txtErrors.setForeground(ThemePalette.TEXT_PRIMARY);
        JScrollPane spErr = new JScrollPane(txtErrors);
        RoundedStyleUtil.styleScrollBorder(spErr, ThemePalette.BORDER_STRONG);

        JLabel lbErrFoot = new JLabel("Perbaiki baris bermasalah di berkas sumber, lalu pilih berkas ulang.");
        lbErrFoot.setForeground(ThemePalette.TEXT_SECONDARY);
        lbErrFoot.putClientProperty(FlatClientProperties.STYLE, "font:11");
        errorBox.add(lbErrHead);
        errorBox.add(spErr, "growx");
        errorBox.add(lbErrFoot);
        errorBox.setVisible(false);

        JPanel footer = new JPanel(new MigLayout("fillx, insets 0", "[grow][pref!]8[pref!]", "[center]"));
        footer.setOpaque(false);
        JButton btnClose = new JButton("Tutup", SvgIconUtil.navy("cancel.svg", 14));
        btnClose.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:10");
        btnClose.addActionListener(e -> ModalDialog.closeAllModal());

        btnApply.setEnabled(false);
        btnApply.setIcon(SvgIconUtil.white("check.svg", 14));
        btnApply.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:10;borderWidth:0;margin:6,14,6,14");
        btnApply.addActionListener(e -> applyValidData());

        footer.add(new JLabel(), "growx");
        footer.add(btnClose);
        footer.add(btnApply);

        add(top, "growx");
        add(progPanel, "growx");
        add(spTable, "growx");
        add(errorBox, "growx, hidemode 3");
        add(footer, "growx");

        FormInputUtil.configureFocusOrder(this, btnBrowse, btnSample, btnApply, btnClose);
    }

    private void chooseAndParseFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Berkas Kuesioner (.csv, .xlsx)", "csv", "xlsx"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path file = chooser.getSelectedFile().toPath();
        lbSelectedFile.setText(file.getFileName().toString());
        progressBar.setValue(0);
        lbPercent.setText("0%");
        btnApply.setEnabled(false);
        errorBox.setVisible(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        new SwingWorker<ImportPreviewResult, Integer>() {
            private Exception failure;

            @Override
            protected ImportPreviewResult doInBackground() {
                try {
                    List<ServiceUnit> units = ServiceRegistry.getInstance().getMasterDataService().listActiveUnits();
                    List<ServqualCriterion> criteria = ServiceRegistry.getInstance().getMasterDataService().listActiveCriteria();
                    return ServiceRegistry.getInstance().getImportParserService()
                            .parseFile(file, units, criteria, this::publish);
                } catch (Exception ex) {
                    failure = ex;
                    return null;
                }
            }

            @Override
            protected void process(List<Integer> chunks) {
                if (!chunks.isEmpty()) {
                    int pct = chunks.getLast();
                    progressBar.setValue(pct);
                    lbPercent.setText(pct + "%");
                }
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                if (failure != null) {
                    progressBar.setValue(0);
                    lbPercent.setText("0%");
                    txtErrors.setText(failure.getMessage());
                    errorBox.setVisible(true);
                    return;
                }
                try {
                    latestPreview = get();
                    populatePreview(latestPreview);
                } catch (Exception ex) {
                    txtErrors.setText(ex.getMessage());
                    errorBox.setVisible(true);
                }
            }
        }.execute();
    }

    private void populatePreview(ImportPreviewResult res) {
        progressBar.setValue(100);
        lbPercent.setText("100%");
        previewModel.setRowCount(0);
        for (ImportRowEntry row : res.allRows()) {
            previewModel.addRow(new Object[]{
                    "#" + row.rowNumber(),
                    row.respondentCode(),
                    row.unitCode(),
                    row.formatScoreSummary(),
                    row.valid() ? "Valid" : "Tidak Valid"
            });
        }
        if (res.hasErrors()) {
            txtErrors.setText(String.join("\n", res.errorMessages()));
            txtErrors.setCaretPosition(0);
            errorBox.setVisible(true);
            btnApply.setEnabled(false);
        } else {
            errorBox.setVisible(false);
            btnApply.setEnabled(!res.validRows().isEmpty());
        }
    }

    private void applyValidData() {
        if (latestPreview == null || latestPreview.hasErrors()) {
            return;
        }
        btnApply.setEnabled(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Integer, Void>() {
            private Exception failure;

            @Override
            protected Integer doInBackground() {
                try {
                    return ServiceRegistry.getInstance().getEvaluationService()
                            .applyImportResult(period.id(), latestPreview);
                } catch (Exception ex) {
                    failure = ex;
                    return 0;
                }
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                if (failure != null) {
                    btnApply.setEnabled(true);
                    AlertUtils.toastError(ImportDialog.this, failure.getMessage());
                    return;
                }
                try {
                    int count = get();
                    ModalDialog.closeAllModal();
                    AlertUtils.toastSuccess(NavigationManager.getMainFrame(),
                            count + " baris penilaian dari " + latestPreview.uniqueRespondentCount()
                                    + " responden berhasil diimpor.");
                    if (onApplied != null) {
                        onApplied.run();
                    }
                } catch (Exception ex) {
                    AlertUtils.toastError(ImportDialog.this, ex.getMessage());
                }
            }
        }.execute();
    }

    private void saveXlsxTemplate() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File("templat_kuesioner_grandwhiz.xlsx"));
        chooser.setFileFilter(new FileNameExtensionFilter("Excel Workbook (*.xlsx)", "xlsx"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath();
        if (!target.getFileName().toString().toLowerCase().endsWith(".xlsx")) {
            target = Path.of(target + ".xlsx");
        }
        try {
            List<ServiceUnit> units = ServiceRegistry.getInstance().getMasterDataService().listActiveUnits();
            List<ServqualCriterion> criteria = ServiceRegistry.getInstance().getMasterDataService().listActiveCriteria();
            ServiceRegistry.getInstance().getImportParserService().writeTemplateXlsx(target, units, criteria);
            AlertUtils.toastSuccess(this, "Templat .xlsx (" + criteria.size() + " kriteria aktif) disimpan ke " + target.getFileName());
        } catch (Exception ex) {
            AlertUtils.toastError(this, ex.getMessage());
        }
    }
}
