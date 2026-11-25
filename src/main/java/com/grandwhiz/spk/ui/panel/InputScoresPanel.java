package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.Criterion;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.EvaluationScore;
import com.grandwhiz.spk.model.ServiceAlternative;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.AppException;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.grandwhiz.spk.util.SessionContext;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.EmptyStatePanel;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.dialog.CsvImportDialog;
import com.grandwhiz.spk.ui.dialog.PeriodDialog;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import java.awt.CardLayout;
import java.awt.Component;
import java.io.File;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;
import raven.modal.Toast;

/**
 * Manajemen periode evaluasi, input matriks skor kepuasan (1.00 - 5.00),
 * impor CSV responden, dan eksekusi perhitungan SMART-SAW (F5, FR-05, FR-06).
 */
public class InputScoresPanel extends BaseForm {

    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")
            .withZone(ZoneId.systemDefault());

    private static final String CARD_MATRIX = "MATRIX";
    private static final String CARD_NO_PERIOD = "NO_PERIOD";

    private JComboBox<EvaluationPeriod> cbxPeriod;
    private JLabel lbPeriodStatus;
    private boolean suppressPeriodCombo = false;

    private CardLayout matrixCardLayout;
    private JPanel matrixContainer;
    private DefaultTableModel matrixModel;
    private JTable tblMatrix;

    private List<Criterion> activeCriteria = new ArrayList<>();
    private List<ServiceAlternative> activeAlternatives = new ArrayList<>();
    private final Map<Long, Integer> rowRespondentCounts = new HashMap<>();

    public InputScoresPanel() {
        init();
        AppEventBus.subscribe(EventType.PERIOD_CHANGED, e -> refreshPeriodsAndMatrix());
        AppEventBus.subscribe(EventType.CRITERIA_UPDATED, e -> loadMatrix());
        AppEventBus.subscribe(EventType.ALTERNATIVES_UPDATED, e -> loadMatrix());
    }

    @Override
    public void formOpen() {
        super.formOpen();
        refreshPeriodsAndMatrix();
    }

    private void init() {
        setBackground(ThemePalette.CANVAS);
        setLayout(new MigLayout("fillx, wrap, insets 14 18 18 18", "[fill]", "[]12[]12[grow,fill]"));

        add(new PageHeaderPanel("input.svg", "Input Skor Kepuasan & Periode", "PROCESS > Input Skor & Periode"));

        JPanel controlCard = new JPanel(new MigLayout("fillx, wrap, insets 12 14 12 14", "[fill]", "[]10[]"));
        controlCard.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        JPanel periodBar = new JPanel(new MigLayout("insets 0, gapx 8", "[][260!][][][][]push", "[]"));
        periodBar.setOpaque(false);

        JLabel lbSelect = new JLabel("Pilih Periode:");
        lbSelect.putClientProperty(FlatClientProperties.STYLE, "font:bold 12;foreground:@secondaryColor");

        cbxPeriod = new JComboBox<>();
        cbxPeriod.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof EvaluationPeriod p) {
                    setText(p.getDisplayLabel() + (p.isActive() ? " (Aktif)" : ""));
                } else {
                    setText("Belum ada periode");
                }
                return this;
            }
        });
        cbxPeriod.addActionListener(e -> {
            if (suppressPeriodCombo) {
                return;
            }
            Object selected = cbxPeriod.getSelectedItem();
            if (selected instanceof EvaluationPeriod p) {
                SessionContext.setActivePeriod(p);
                AppEventBus.publish(EventType.PERIOD_CHANGED);
            }
        });

        JButton btnNewPeriod = new JButton("Periode Baru", SvgIconUtil.icon("add_white.svg", 0.8f));
        btnNewPeriod.putClientProperty(FlatClientProperties.STYLE, "background:@accentColor;foreground:rgb(255,255,255);font:bold 12");
        btnNewPeriod.addActionListener(e -> PeriodDialog.showDialog(null, created -> refreshPeriodsAndMatrix()));

        JButton btnEditPeriod = new JButton("Ubah", SvgIconUtil.icon("edit.svg", 0.4f));
        btnEditPeriod.addActionListener(e -> editSelectedPeriod());

        JButton btnActivate = new JButton("Aktifkan", SvgIconUtil.icon("check.svg", 0.4f));
        btnActivate.addActionListener(e -> activateSelectedPeriod());

        lbPeriodStatus = new JLabel("");
        lbPeriodStatus.setForeground(ThemePalette.TEXT_SECONDARY);
        lbPeriodStatus.putClientProperty(FlatClientProperties.STYLE, "font:12");

        periodBar.add(lbSelect);
        periodBar.add(cbxPeriod, "h 32!");
        periodBar.add(btnNewPeriod, "h 32!");
        periodBar.add(btnEditPeriod, "h 32!");
        periodBar.add(btnActivate, "h 32!");
        periodBar.add(lbPeriodStatus);

        JPanel actionBar = new JPanel(new MigLayout("insets 0, gapx 8", "[][]push[][]", "[]"));
        actionBar.setOpaque(false);

        JButton btnTemplateCsv = new JButton("Download Template CSV");
        btnTemplateCsv.addActionListener(e -> downloadTemplateCsv());

        JButton btnImportCsv = new JButton("Impor CSV Responden");
        btnImportCsv.addActionListener(e -> openCsvImportDialog());

        JButton btnSaveScores = new JButton("Simpan Skor", SvgIconUtil.icon("save.svg", 0.45f));
        btnSaveScores.addActionListener(e -> saveMatrixOnly());

        JButton btnCalculate = new JButton("Hitung SMART & SAW", SvgIconUtil.icon("process.svg", 0.45f));
        btnCalculate.putClientProperty(FlatClientProperties.STYLE, "background:@accentColor;foreground:rgb(255,255,255);font:bold 13");
        btnCalculate.addActionListener(e -> saveAndCalculate());

        actionBar.add(btnTemplateCsv, "h 34!");
        actionBar.add(btnImportCsv, "h 34!");
        actionBar.add(btnSaveScores, "h 34!");
        actionBar.add(btnCalculate, "h 34!");

        controlCard.add(periodBar);
        controlCard.add(actionBar);

        matrixCardLayout = new CardLayout();
        matrixContainer = new JPanel(matrixCardLayout);
        matrixContainer.setOpaque(false);

        JPanel matrixCard = new JPanel(new MigLayout("fill, wrap, insets 14", "[grow,fill]", "[]8[grow,fill]"));
        matrixCard.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        JLabel lbScaleNote = new JLabel(
                "Skor Persepsi Kinerja (Skala Likert 1.00 - 5.00). Sel kuning menandakan sel masih kosong; sel merah menandakan nilai di luar rentang valid.");
        lbScaleNote.setForeground(ThemePalette.TEXT_SECONDARY);
        lbScaleNote.putClientProperty(FlatClientProperties.STYLE, "font:12");

        matrixModel = new DefaultTableModel();
        tblMatrix = new JTable(matrixModel);
        tblMatrix.getTableHeader().setReorderingAllowed(false);
        tblMatrix.setRowHeight(36);
        tblMatrix.putClientProperty(FlatClientProperties.STYLE, "showHorizontalLines:true;intercellSpacing:0,1");

        JScrollPane scroll = new JScrollPane(tblMatrix);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        matrixCard.add(lbScaleNote);
        matrixCard.add(scroll, "grow");

        EmptyStatePanel noPeriodPanel = new EmptyStatePanel(
                "input.svg",
                "Belum Ada Periode Evaluasi",
                "Silakan buat periode evaluasi baru terlebih dahulu untuk mengisi skor kepuasan layanan hotel.",
                "Buat Periode Baru",
                () -> PeriodDialog.showDialog(null, created -> refreshPeriodsAndMatrix()));

        matrixContainer.add(matrixCard, CARD_MATRIX);
        matrixContainer.add(noPeriodPanel, CARD_NO_PERIOD);

        add(controlCard);
        add(matrixContainer, "grow");
    }

    private void refreshPeriodsAndMatrix() {
        suppressPeriodCombo = true;
        try {
            List<EvaluationPeriod> periods = ServiceRegistry.get().evaluationService().listAllPeriods();
            cbxPeriod.removeAllItems();
            if (periods.isEmpty()) {
                cbxPeriod.addItem(null);
                lbPeriodStatus.setText("Belum ada periode");
                matrixCardLayout.show(matrixContainer, CARD_NO_PERIOD);
                return;
            }
            for (EvaluationPeriod p : periods) {
                cbxPeriod.addItem(p);
            }
            EvaluationPeriod target = SessionContext.getActivePeriod();
            int idx = 0;
            if (target != null) {
                for (int i = 0; i < periods.size(); i++) {
                    if (periods.get(i).getId() == target.getId()) {
                        idx = i;
                        break;
                    }
                }
            }
            cbxPeriod.setSelectedIndex(idx);
            EvaluationPeriod selected = periods.get(idx);
            SessionContext.setActivePeriod(selected);
            updatePeriodStatusLabel(selected);
            matrixCardLayout.show(matrixContainer, CARD_MATRIX);
        } finally {
            suppressPeriodCombo = false;
        }
        loadMatrix();
    }

    private void updatePeriodStatusLabel(EvaluationPeriod period) {
        if (period.getCalculatedAt() != null) {
            lbPeriodStatus.setForeground(ThemePalette.RANK_EXCELLENT_FG);
            lbPeriodStatus.setText("Terakhir dihitung: " + TS_FORMAT.format(period.getCalculatedAt()));
        } else {
            lbPeriodStatus.setForeground(ThemePalette.RANK_MONITOR_FG);
            lbPeriodStatus.setText("Status: Belum dihitung");
        }
    }

    private void loadMatrix() {
        EvaluationPeriod selected = getSelectedPeriod();
        if (selected == null) {
            matrixCardLayout.show(matrixContainer, CARD_NO_PERIOD);
            return;
        }
        matrixCardLayout.show(matrixContainer, CARD_MATRIX);

        var master = ServiceRegistry.get().masterDataService();
        activeCriteria = master.listActiveCriteria();
        activeAlternatives = master.listActiveAlternatives();
        List<EvaluationScore> existingScores = ServiceRegistry.get().evaluationService().getScoresForPeriod(selected.getId());

        Map<String, EvaluationScore> lookup = new HashMap<>();
        rowRespondentCounts.clear();
        for (EvaluationScore s : existingScores) {
            lookup.put(s.getAlternativeId() + ":" + s.getCriterionId(), s);
            rowRespondentCounts.merge(s.getAlternativeId(), s.getRespondentCount(), Math::max);
        }

        List<String> columns = new ArrayList<>();
        columns.add("Kode");
        columns.add("Unit Layanan");
        for (Criterion c : activeCriteria) {
            columns.add(c.getCode() + " (" + NumberFormatUtil.formatDecimal4(c.getNormalizedWeight()) + ")");
        }
        columns.add("Responden");

        matrixModel = new DefaultTableModel(columns.toArray(), 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column >= 2;
            }
        };

        for (ServiceAlternative alt : activeAlternatives) {
            Object[] row = new Object[columns.size()];
            row[0] = alt.getCode();
            row[1] = alt.getName();
            for (int j = 0; j < activeCriteria.size(); j++) {
                EvaluationScore cell = lookup.get(alt.getId() + ":" + activeCriteria.get(j).getId());
                row[2 + j] = cell != null ? NumberFormatUtil.formatScore(cell.getScoreValue()) : "";
            }
            row[2 + activeCriteria.size()] = rowRespondentCounts.getOrDefault(alt.getId(), 0);
            matrixModel.addRow(row);
        }

        tblMatrix.setModel(matrixModel);
        tblMatrix.getColumnModel().getColumn(0).setMaxWidth(65);
        tblMatrix.getColumnModel().getColumn(1).setPreferredWidth(240);
        tblMatrix.getColumnModel().getColumn(columns.size() - 1).setMaxWidth(95);

        MatrixScoreCellRenderer scoreRenderer = new MatrixScoreCellRenderer();
        for (int j = 0; j < activeCriteria.size(); j++) {
            tblMatrix.getColumnModel().getColumn(2 + j).setCellRenderer(scoreRenderer);
        }
        DefaultTableCellRenderer intRenderer = new DefaultTableCellRenderer();
        intRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        tblMatrix.getColumnModel().getColumn(columns.size() - 1).setCellRenderer(intRenderer);
    }

    private EvaluationPeriod getSelectedPeriod() {
        Object obj = cbxPeriod.getSelectedItem();
        return obj instanceof EvaluationPeriod p ? p : null;
    }

    private void editSelectedPeriod() {
        EvaluationPeriod selected = getSelectedPeriod();
        if (selected == null) {
            Toast.show(this, Toast.Type.INFO, "Belum ada periode yang dipilih.", AlertUtils.getOptionAlert());
            return;
        }
        PeriodDialog.showDialog(selected, updated -> refreshPeriodsAndMatrix());
    }

    private void activateSelectedPeriod() {
        EvaluationPeriod selected = getSelectedPeriod();
        if (selected == null) {
            Toast.show(this, Toast.Type.INFO, "Belum ada periode yang dipilih.", AlertUtils.getOptionAlert());
            return;
        }
        try {
            ServiceRegistry.get().evaluationService().activatePeriod(selected.getId());
            refreshPeriodsAndMatrix();
            Toast.show(this, Toast.Type.SUCCESS,
                    "Periode " + selected.getPeriodCode() + " diaktifkan.", AlertUtils.getOptionAlert());
        } catch (AppException ex) {
            Toast.show(this, Toast.Type.ERROR, ex.getMessage(), AlertUtils.getOptionAlert());
        }
    }

    private void downloadTemplateCsv() {
        if (activeCriteria.isEmpty() || activeAlternatives.isEmpty()) {
            Toast.show(this, Toast.Type.WARNING, "Data kriteria atau alternatif aktif belum tersedia.", AlertUtils.getOptionAlert());
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Template CSV Kuesioner");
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
            ServiceRegistry.get().csvImportService().writeCsvTemplate(path, activeCriteria, activeAlternatives);
            Toast.show(this, Toast.Type.SUCCESS,
                    "Template CSV disimpan ke " + path.getFileName(), AlertUtils.getOptionAlert());
        } catch (AppException ex) {
            Toast.show(this, Toast.Type.ERROR, ex.getMessage(), AlertUtils.getOptionAlert());
        }
    }

    private void openCsvImportDialog() {
        EvaluationPeriod selected = getSelectedPeriod();
        if (selected == null) {
            Toast.show(this, Toast.Type.INFO, "Buat atau pilih periode evaluasi terlebih dahulu.", AlertUtils.getOptionAlert());
            return;
        }
        CsvImportDialog.showDialog(selected.getId(), activeAlternatives, activeCriteria, importedScores -> {
            applyImportedScoresToTable(importedScores);
            Toast.show(this, Toast.Type.SUCCESS,
                    "Rata-rata skor CSV diterapkan ke matriks. Klik 'Simpan Skor' atau 'Hitung SMART & SAW'.",
                    AlertUtils.getOptionAlert());
        });
    }

    private void applyImportedScoresToTable(List<EvaluationScore> importedScores) {
        Map<String, EvaluationScore> map = new HashMap<>();
        Map<Long, Integer> respByAlt = new HashMap<>();
        for (EvaluationScore s : importedScores) {
            map.put(s.getAlternativeId() + ":" + s.getCriterionId(), s);
            respByAlt.merge(s.getAlternativeId(), s.getRespondentCount(), Math::max);
        }

        int respCol = 2 + activeCriteria.size();
        for (int i = 0; i < activeAlternatives.size(); i++) {
            ServiceAlternative alt = activeAlternatives.get(i);
            for (int j = 0; j < activeCriteria.size(); j++) {
                Criterion crit = activeCriteria.get(j);
                EvaluationScore s = map.get(alt.getId() + ":" + crit.getId());
                if (s != null) {
                    matrixModel.setValueAt(NumberFormatUtil.formatScore(s.getScoreValue()), i, 2 + j);
                }
            }
            Integer resp = respByAlt.get(alt.getId());
            if (resp != null) {
                matrixModel.setValueAt(resp, i, respCol);
            }
        }
    }

    private List<EvaluationScore> collectValidatedScores(EvaluationPeriod period) {
        if (tblMatrix.isEditing() && tblMatrix.getCellEditor() != null) {
            tblMatrix.getCellEditor().stopCellEditing();
        }
        List<EvaluationScore> scores = new ArrayList<>();
        int respCol = 2 + activeCriteria.size();

        for (int i = 0; i < activeAlternatives.size(); i++) {
            ServiceAlternative alt = activeAlternatives.get(i);
            int respondents = parseNonNegativeInt(matrixModel.getValueAt(i, respCol));
            for (int j = 0; j < activeCriteria.size(); j++) {
                Criterion crit = activeCriteria.get(j);
                Object rawCell = matrixModel.getValueAt(i, 2 + j);
                String text = rawCell != null ? rawCell.toString().trim().replace(',', '.') : "";
                if (text.isEmpty()) {
                    throw new IllegalArgumentException(
                            "Sel skor kosong pada " + alt.getCode() + " (" + alt.getName() + ") kolom " + crit.getCode() + ".");
                }
                double val;
                try {
                    val = Double.parseDouble(text);
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException(
                            "Nilai '" + text + "' pada " + alt.getCode() + " × " + crit.getCode() + " bukan angka valid.");
                }
                if (Double.isNaN(val) || Double.isInfinite(val) || val < 1.0 || val > 5.0) {
                    throw new IllegalArgumentException(
                            "Skor persepsi harus bernilai antara 1.00 hingga 5.00 pada baris "
                                    + alt.getCode() + " (" + alt.getName() + ") kolom " + crit.getCode() + ".");
                }
                scores.add(new EvaluationScore(0, period.getId(), alt.getId(), crit.getId(), val, respondents));
            }
        }
        return scores;
    }

    private void saveMatrixOnly() {
        EvaluationPeriod selected = getSelectedPeriod();
        if (selected == null) {
            Toast.show(this, Toast.Type.INFO, "Buat atau pilih periode evaluasi terlebih dahulu.", AlertUtils.getOptionAlert());
            return;
        }
        try {
            List<EvaluationScore> scores = collectValidatedScores(selected);
            ServiceRegistry.get().evaluationService().saveScores(selected.getId(), scores);
            loadMatrix();
            Toast.show(this, Toast.Type.SUCCESS,
                    "Matriks skor untuk periode " + selected.getPeriodCode() + " berhasil disimpan.",
                    AlertUtils.getOptionAlert());
        } catch (IllegalArgumentException | AppException ex) {
            Toast.show(this, Toast.Type.WARNING, ex.getMessage(), AlertUtils.getOptionAlert());
        }
    }

    private void saveAndCalculate() {
        EvaluationPeriod selected = getSelectedPeriod();
        if (selected == null) {
            Toast.show(this, Toast.Type.INFO, "Buat atau pilih periode evaluasi terlebih dahulu.", AlertUtils.getOptionAlert());
            return;
        }
        try {
            List<EvaluationScore> scores = collectValidatedScores(selected);
            var evalService = ServiceRegistry.get().evaluationService();
            evalService.saveScores(selected.getId(), scores);
            evalService.calculateAndSave(selected.getId());
            Toast.show(NavigationManager.getMainFrame(), Toast.Type.SUCCESS,
                    "Perhitungan SMART & SAW periode " + selected.getPeriodCode() + " selesai!",
                    AlertUtils.getOptionAlert());
            NavigationManager.navigateTo(ResultsPanel.class);
        } catch (IllegalArgumentException | AppException ex) {
            Toast.show(this, Toast.Type.WARNING, ex.getMessage(), AlertUtils.getOptionAlert());
        }
    }

    private int parseNonNegativeInt(Object value) {
        if (value == null) {
            return 0;
        }
        try {
            int parsed = Integer.parseInt(value.toString().trim());
            return Math.max(0, parsed);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static final class MatrixScoreCellRenderer extends DefaultTableCellRenderer {
        MatrixScoreCellRenderer() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            Component comp = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            String text = value != null ? value.toString().trim().replace(',', '.') : "";
            if (!isSelected) {
                if (text.isEmpty()) {
                    comp.setBackground(ThemePalette.RANK_MONITOR_BG);
                    comp.setForeground(ThemePalette.RANK_MONITOR_FG);
                } else {
                    try {
                        double v = Double.parseDouble(text);
                        if (v < 1.0 || v > 5.0 || Double.isNaN(v)) {
                            comp.setBackground(ThemePalette.RANK_PRIORITY_BG);
                            comp.setForeground(ThemePalette.RANK_PRIORITY_FG);
                        } else {
                            comp.setBackground(table.getBackground());
                            comp.setForeground(ThemePalette.TEXT_PRIMARY);
                        }
                    } catch (NumberFormatException ex) {
                        comp.setBackground(ThemePalette.RANK_PRIORITY_BG);
                        comp.setForeground(ThemePalette.RANK_PRIORITY_FG);
                    }
                }
            }
            if (comp instanceof JLabel lbl) {
                lbl.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 12));
            }
            return comp;
        }
    }
}
