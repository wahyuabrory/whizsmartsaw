package com.grandwhiz.spk.ui.dialog;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.Criterion;
import com.grandwhiz.spk.model.EvaluationScore;
import com.grandwhiz.spk.model.ServiceAlternative;
import com.grandwhiz.spk.service.CsvImportService.CsvImportPreview;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.ModalBorder;
import com.grandwhiz.spk.ui.component.NumericCellRenderer;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import java.awt.Color;
import java.awt.Cursor;
import java.io.File;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;
import raven.modal.Toast;
import raven.modal.option.Option;

/**
 * Dialog pratinjau impor berkas CSV data survei responden ke matriks evaluasi.
 */
public class CsvImportDialog extends JPanel {

    private final long periodId;
    private final List<ServiceAlternative> alternatives;
    private final List<Criterion> criteria;
    private final Consumer<List<EvaluationScore>> onApply;

    private JLabel lbFileStatus;
    private JLabel lbSummary;
    private JTable tblPreview;
    private DefaultTableModel previewModel;
    private JTextArea txtErrors;
    private JScrollPane scrollErrors;
    private JButton btnBrowse;
    private JButton btnApply;
    private CsvImportPreview currentPreview;

    public static void showDialog(
            long periodId,
            List<ServiceAlternative> alternatives,
            List<Criterion> criteria,
            Consumer<List<EvaluationScore>> onApply) {
        CsvImportDialog content = new CsvImportDialog(periodId, alternatives, criteria, onApply);
        Option option = ModalDialog.createOption();
        option.setBackground(Color.BLACK);
        ModalDialog.showModal(NavigationManager.getMainFrame(),
                new ModalBorder(content, "Impor Data Survei Responden (CSV)"), option);
    }

    private CsvImportDialog(
            long periodId,
            List<ServiceAlternative> alternatives,
            List<Criterion> criteria,
            Consumer<List<EvaluationScore>> onApply) {
        this.periodId = periodId;
        this.alternatives = alternatives;
        this.criteria = criteria;
        this.onApply = onApply;
        init();
    }

    private void init() {
        setLayout(new MigLayout("fillx, wrap, insets 8 30 14 30, width 720", "[fill]", "[]8[]10[220!]8[90!]14[]"));

        JPanel topActions = new JPanel(new MigLayout("insets 0, gapx 8", "[][][]push", "[]"));
        topActions.setOpaque(false);

        JButton btnTemplate = new JButton("Download Template CSV");
        btnTemplate.addActionListener(e -> downloadTemplate());

        btnBrowse = new JButton("Pilih Berkas CSV...");
        btnBrowse.putClientProperty(FlatClientProperties.STYLE, "background:@accentColor;foreground:rgb(255,255,255);font:bold 12");
        btnBrowse.addActionListener(e -> chooseAndParseCsv());

        lbFileStatus = new JLabel("Belum ada berkas dipilih.");
        lbFileStatus.setForeground(ThemePalette.TEXT_SECONDARY);

        topActions.add(btnBrowse, "h 34!");
        topActions.add(btnTemplate, "h 34!");
        topActions.add(lbFileStatus);

        lbSummary = new JLabel("Format kolom wajib: respondent_id, alternative_code, dan kode seluruh kriteria aktif.");
        lbSummary.putClientProperty(FlatClientProperties.STYLE, "font:12");
        lbSummary.setForeground(ThemePalette.TEXT_SECONDARY);

        previewModel = new DefaultTableModel(
                new Object[]{"Kode", "Layanan Hotel", "Kriteria", "Rata-rata Skor", "Responden"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblPreview = new JTable(previewModel);
        tblPreview.getColumnModel().getColumn(0).setMaxWidth(70);
        tblPreview.getColumnModel().getColumn(2).setMaxWidth(90);
        tblPreview.getColumnModel().getColumn(3).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.SCORE_2));
        tblPreview.getColumnModel().getColumn(4).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.INTEGER));
        JScrollPane scrollPreview = new JScrollPane(tblPreview);

        txtErrors = new JTextArea();
        txtErrors.setEditable(false);
        txtErrors.setForeground(ThemePalette.RANK_PRIORITY_FG);
        txtErrors.setBackground(ThemePalette.RANK_PRIORITY_BG);
        scrollErrors = new JScrollPane(txtErrors);
        scrollErrors.setVisible(false);

        JPanel footerActions = new JPanel(new MigLayout("insets 0", "push[][]"));
        footerActions.setOpaque(false);
        JButton btnCancel = new JButton("Tutup");
        btnCancel.addActionListener(e -> ModalDialog.closeAllModal());

        btnApply = new JButton("Terapkan ke Matriks");
        btnApply.setEnabled(false);
        btnApply.putClientProperty(FlatClientProperties.STYLE, "background:@accentColor;foreground:rgb(255,255,255);font:bold 12");
        btnApply.addActionListener(e -> applyResult());

        footerActions.add(btnCancel, "h 34!");
        footerActions.add(btnApply, "h 34!");

        add(topActions);
        add(lbSummary);
        add(scrollPreview, "grow");
        add(scrollErrors, "grow");
        add(footerActions, "growx");
    }

    private void downloadTemplate() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Template CSV");
        chooser.setSelectedFile(new File("template_survei_hotel.csv"));
        chooser.setFileFilter(new FileNameExtensionFilter("Berkas CSV (*.csv)", "csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path path = chooser.getSelectedFile().toPath();
        if (!path.toString().toLowerCase().endsWith(".csv")) {
            path = Path.of(path + ".csv");
        }
        try {
            ServiceRegistry.get().csvImportService().writeCsvTemplate(path, criteria, alternatives);
            Toast.show(this, Toast.Type.SUCCESS,
                    "Template CSV berhasil disimpan ke " + path.getFileName(), AlertUtils.getOptionAlert());
        } catch (Exception ex) {
            Toast.show(this, Toast.Type.ERROR, ex.getMessage(), AlertUtils.getOptionAlert());
        }
    }

    private void chooseAndParseCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Pilih Berkas CSV Kuesioner");
        chooser.setFileFilter(new FileNameExtensionFilter("Berkas CSV (*.csv)", "csv"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path selectedPath = chooser.getSelectedFile().toPath();
        lbFileStatus.setText("Memproses: " + selectedPath.getFileName());
        btnBrowse.setEnabled(false);
        btnApply.setEnabled(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        SwingWorker<CsvImportPreview, Void> worker = new SwingWorker<>() {
            @Override
            protected CsvImportPreview doInBackground() {
                return ServiceRegistry.get().csvImportService()
                        .parseAndAggregate(selectedPath, periodId, alternatives, criteria);
            }

            @Override
            protected void done() {
                btnBrowse.setEnabled(true);
                setCursor(Cursor.getDefaultCursor());
                try {
                    CsvImportPreview preview = get();
                    renderPreview(selectedPath.getFileName().toString(), preview);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    lbFileStatus.setText("Gagal membaca berkas");
                    Toast.show(CsvImportDialog.this, Toast.Type.ERROR,
                            cause.getMessage(), AlertUtils.getOptionAlert());
                }
            }
        };
        worker.execute();
    }

    private void renderPreview(String fileName, CsvImportPreview preview) {
        this.currentPreview = preview;
        previewModel.setRowCount(0);

        Map<Long, ServiceAlternative> altMap = new HashMap<>();
        for (ServiceAlternative a : alternatives) {
            altMap.put(a.getId(), a);
        }
        Map<Long, Criterion> critMap = new HashMap<>();
        for (Criterion c : criteria) {
            critMap.put(c.getId(), c);
        }

        for (EvaluationScore s : preview.getAggregatedScores()) {
            ServiceAlternative alt = altMap.get(s.getAlternativeId());
            Criterion crit = critMap.get(s.getCriterionId());
            previewModel.addRow(new Object[]{
                    alt != null ? alt.getCode() : s.getAlternativeId(),
                    alt != null ? alt.getName() : "-",
                    crit != null ? crit.getCode() : s.getCriterionId(),
                    s.getScoreValue(),
                    s.getRespondentCount()
            });
        }

        lbFileStatus.setText("Berkas: " + fileName);
        if (preview.hasErrors()) {
            lbSummary.setForeground(ThemePalette.RANK_PRIORITY_FG);
            lbSummary.setText(String.format(
                    "Ditemukan %d baris bermasalah dari %d baris data. Perbaiki berkas CSV sebelum menerapkan.",
                    preview.getErrors().size(), preview.getTotalDataRows()));
            txtErrors.setText(String.join("\n", preview.getErrors()));
            txtErrors.setCaretPosition(0);
            scrollErrors.setVisible(true);
            btnApply.setEnabled(false);
        } else {
            lbSummary.setForeground(ThemePalette.RANK_EXCELLENT_FG);
            lbSummary.setText(String.format(
                    "Validasi sukses: %d baris responden diagregasikan menjadi %d sel matriks.",
                    preview.getValidRows(), preview.getAggregatedScores().size()));
            txtErrors.setText("");
            scrollErrors.setVisible(false);
            btnApply.setEnabled(!preview.getAggregatedScores().isEmpty());
        }
        revalidate();
        repaint();
    }

    private void applyResult() {
        if (currentPreview == null || currentPreview.hasErrors() || currentPreview.getAggregatedScores().isEmpty()) {
            return;
        }
        List<EvaluationScore> scores = currentPreview.getAggregatedScores();
        ModalDialog.closeAllModal();
        if (onApply != null) {
            onApply.accept(scores);
        }
    }
}
