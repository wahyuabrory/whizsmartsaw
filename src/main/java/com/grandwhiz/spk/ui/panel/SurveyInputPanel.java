package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.ServiceUnit;
import com.grandwhiz.spk.model.SurveyRespondent;
import com.grandwhiz.spk.model.UnitCompletenessSummary;
import com.grandwhiz.spk.service.EvaluationService;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.ModalBorder;
import com.grandwhiz.spk.ui.component.NumericCellRenderer;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.StatusBadgeRenderer;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.component.TableStyleUtil;
import com.grandwhiz.spk.ui.dialog.ImportDialog;
import com.grandwhiz.spk.ui.dialog.PeriodDialog;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.SessionContext;
import com.grandwhiz.spk.util.ValidationException;
import java.awt.Dimension;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;

/**
 * Layar 5 sesuai wireframe Gambar 4.14: Input Manual & Impor Kuesioner (.csv / .xlsx).
 */
public class SurveyInputPanel extends BaseForm {

    private static final DateTimeFormatter TS_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("Asia/Jakarta"));

    private final JLabel lbPeriodSummary = new JLabel("Periode: -");
    private final JLabel lbCompletenessBadge = new JLabel("Kelengkapan Unit: 0/0 (Min. 1 responden)");

    private final JTextField txtRespondentCode = new JTextField();
    private final JComboBox<ServiceUnit> unitCombo = new JComboBox<>();
    private final JSpinner[] scoreSpinners = new JSpinner[5];
    private final JButton btnSaveManual = new JButton("Simpan Skor Responden");
    private final JButton btnCalculate = new JButton("Hitung Penilaian");
    private final JButton btnImport = new JButton("Impor Berkas (.csv/.xlsx)");
    private final JButton btnClearData = new JButton("Reset Data Draft");

    private final DefaultTableModel unitCompletenessModel = new DefaultTableModel(
            new Object[]{"Kode", "Unit Layanan Aktif", "Jml. Responden", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable unitCompletenessTable = new JTable(unitCompletenessModel);

    private final DefaultTableModel respondentModel = new DefaultTableModel(
            new Object[]{"Kode Responden", "Sumber Entri", "Waktu Simpan"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable respondentTable = new JTable(respondentModel);

    public SurveyInputPanel() {
        setLayout(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[pref!]10[pref!]12[0, grow, fill]"));
        setMinimumSize(new Dimension(0, 0));
        setBackground(ThemePalette.CANVAS);

        add(new PageHeaderPanel(
                "Input Manual & Impor Kuesioner",
                "PROCESS > Input Skor & Impor",
                "input.svg"), "growx");
        add(buildControlBar(), "growx");
        add(buildBodySplit(), "grow, push");

        subscribeEvent(EventType.PERIOD_CHANGED, e -> loadData());
        subscribeEvent(EventType.ALTERNATIVES_UPDATED, e -> loadData());
        subscribeEvent(EventType.SCORES_UPDATED, e -> loadData());
    }

    private JPanel buildControlBar() {
        JPanel bar = new JPanel(new MigLayout("wrap, fillx, insets 12 16 12 16", "[0, grow, fill]", "[pref!]10[pref!]"));
        bar.setMinimumSize(new Dimension(0, 0));
        bar.setBackground(ThemePalette.SURFACE);
        bar.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        bar.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        JPanel row1 = new JPanel(new MigLayout("fillx, insets 0", "[0, grow][pref!]8[pref!]", "[center]"));
        row1.setMinimumSize(new Dimension(0, 0));
        row1.setOpaque(false);
        lbPeriodSummary.setForeground(ThemePalette.TEXT_PRIMARY);
        lbPeriodSummary.putClientProperty(FlatClientProperties.STYLE, "font:bold 13");

        JButton btnNewPeriod = new JButton("Periode Baru");
        btnNewPeriod.setIcon(SvgIconUtil.navy("add.svg", 14));
        btnNewPeriod.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8");
        btnNewPeriod.addActionListener(e -> {
            PeriodDialog dialog = new PeriodDialog(null, saved -> NavigationManager.refreshPeriodsAndSelect(saved.id()));
            ModalDialog.showModal(
                    NavigationManager.getMainFrame(),
                    new ModalBorder(dialog, "Tambah Periode Evaluasi Baru", ModalBorder.DEFAULT_OPTION, null),
                    AlertUtils.defaultOption());
        });

        lbCompletenessBadge.setOpaque(true);
        lbCompletenessBadge.setBackground(ThemePalette.BLUE_SUBTLE_BG);
        lbCompletenessBadge.setForeground(ThemePalette.ACCENT_NAVY);
        lbCompletenessBadge.putClientProperty(FlatClientProperties.STYLE, "font:bold 12;arc:8");
        lbCompletenessBadge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemePalette.BORDER_STRONG, 1, true),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)));

        row1.add(lbPeriodSummary, "wmin 0, growx");
        row1.add(btnNewPeriod);
        row1.add(lbCompletenessBadge);

        JPanel row2 = new JPanel(new MigLayout("fillx, novisualpadding, insets 0", "[0:pref:pref]6[0:pref:pref]6[0:pref:pref][0, grow][0:pref:pref]6[0:pref:pref]", "[center]"));
        row2.setMinimumSize(new Dimension(0, 0));
        row2.setOpaque(false);

        JButton btnTplCsv = new JButton("Templat .csv");
        btnTplCsv.setIcon(SvgIconUtil.navy("download.svg", 14));
        btnTplCsv.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8;margin:5,10,5,10");
        btnTplCsv.addActionListener(e -> downloadTemplate(false));

        JButton btnTplXlsx = new JButton("Templat .xlsx");
        btnTplXlsx.setIcon(SvgIconUtil.navy("download.svg", 14));
        btnTplXlsx.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8;margin:5,10,5,10");
        btnTplXlsx.addActionListener(e -> downloadTemplate(true));

        btnImport.setText("Impor (.csv/.xlsx)");

        btnImport.setIcon(SvgIconUtil.navy("upload.svg", 14));
        btnImport.putClientProperty(FlatClientProperties.STYLE,
                "background:#EFF6FF;foreground:#01305C;borderColor:#01305C;borderWidth:1;font:bold 12;arc:8;margin:5,10,5,10");
        btnImport.addActionListener(e -> openImportModal());

        btnClearData.setIcon(SvgIconUtil.navy("reset.svg", 14));
        btnClearData.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#0F172A;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8;margin:5,10,5,10");
        btnClearData.addActionListener(e -> handleClearSurveyData());

        btnCalculate.setIcon(SvgIconUtil.white("process.svg", 14));
        btnCalculate.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:8;borderWidth:0;margin:5,12,5,12");
        btnCalculate.addActionListener(e -> handleCalculateNow());

        row2.add(btnTplCsv);
        row2.add(btnTplXlsx);
        row2.add(btnImport);
        row2.add(new JLabel(), "growx");
        row2.add(btnClearData);
        row2.add(btnCalculate);

        bar.add(row1, "growx");
        bar.add(row2, "growx");
        return bar;
    }

    private JPanel buildBodySplit() {
        JPanel split = new JPanel(new MigLayout("fill, insets 0, gap 12", "[0, grow 42, fill][0, grow 58, fill]", "[0, grow, fill]"));
        split.setMinimumSize(new Dimension(0, 0));
        split.setOpaque(false);

        JPanel leftForm = new JPanel(new MigLayout(
                "wrap 2, fillx, insets 14 16 14 16",
                "[0, grow][100!]",
                "[]10[]4[]10[]4[]12[]8[]6[]6[]6[]6[]14[]14[0, grow]"));
        leftForm.setMinimumSize(new Dimension(0, 0));
        leftForm.setBackground(ThemePalette.SURFACE);
        leftForm.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        leftForm.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        JLabel lbFormTitle = new JLabel("Form Input Manual Skor (Skala 1-5)");
        lbFormTitle.setForeground(ThemePalette.ACCENT_NAVY);
        lbFormTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 14");

        leftForm.add(lbFormTitle, "span 2, wmin 0, growx");
        leftForm.add(label("Kode Responden"), "span 2, wmin 0, growx");
        txtRespondentCode.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "ID Responden (misal: R51)");
        txtRespondentCode.setMinimumSize(new Dimension(0, 34));
        txtRespondentCode.setPreferredSize(new Dimension(0, 34));
        leftForm.add(txtRespondentCode, "span 2, wmin 0, growx");

        leftForm.add(label("Unit Pelayanan Target"), "span 2, wmin 0, growx");
        unitCombo.setMinimumSize(new Dimension(0, 34));
        unitCombo.setPreferredSize(new Dimension(0, 34));
        leftForm.add(unitCombo, "span 2, wmin 0, growx");

        JLabel lbScoresHeader = new JLabel("Skor Penilaian (Skala 1-5):");
        lbScoresHeader.setForeground(ThemePalette.TEXT_SECONDARY);
        lbScoresHeader.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        leftForm.add(lbScoresHeader, "span 2, wmin 0, growx");

        String[] dimLabels = {
            "C1 - Bukti Fisik",
            "C2 - Keandalan",
            "C3 - Daya Tanggap",
            "C4 - Jaminan",
            "C5 - Empati"
        };
        for (int i = 0; i < 5; i++) {
            scoreSpinners[i] = new JSpinner(new SpinnerNumberModel(4, 1, 5, 1));
            scoreSpinners[i].setPreferredSize(new Dimension(100, 32));
            leftForm.add(label(dimLabels[i]), "wmin 0, growx");
            leftForm.add(scoreSpinners[i], "growx");
        }

        btnSaveManual.setIcon(SvgIconUtil.white("save_white.svg", 14));
        btnSaveManual.setMinimumSize(new Dimension(0, 38));
        btnSaveManual.setPreferredSize(new Dimension(0, 38));
        btnSaveManual.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:8;borderWidth:0");
        btnSaveManual.addActionListener(e -> handleSaveManual());
        leftForm.add(btnSaveManual, "span 2, wmin 0, growx");

        JPanel rightCol = new JPanel(new MigLayout("wrap, fill, insets 0, gap 12", "[0, grow, fill]", "[0, grow 52, fill][0, grow 48, fill]"));
        rightCol.setMinimumSize(new Dimension(0, 0));
        rightCol.setOpaque(false);

        JPanel compCard = new JPanel(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[pref!]8[0, grow, fill]"));
        compCard.setMinimumSize(new Dimension(0, 0));
        compCard.setBackground(ThemePalette.SURFACE);
        compCard.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        compCard.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));
        JLabel lbCompTitle = new JLabel("Kelengkapan Responden per Unit (Min. 1 Responden)");
        lbCompTitle.setForeground(ThemePalette.ACCENT_NAVY);
        lbCompTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 14");

        TableStyleUtil.applyDefaultStyle(unitCompletenessTable);
        unitCompletenessTable.getColumnModel().getColumn(0).setPreferredWidth(64);
        unitCompletenessTable.getColumnModel().getColumn(1).setPreferredWidth(250);
        unitCompletenessTable.getColumnModel().getColumn(2).setPreferredWidth(110);
        unitCompletenessTable.getColumnModel().getColumn(3).setPreferredWidth(120);
        unitCompletenessTable.getColumnModel().getColumn(2).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.INTEGER));
        unitCompletenessTable.getColumnModel().getColumn(3).setCellRenderer(new StatusBadgeRenderer());
        JScrollPane spComp = new JScrollPane(unitCompletenessTable);
        TableStyleUtil.styleScrollPane(spComp);
        compCard.add(lbCompTitle, "wmin 0, growx");
        compCard.add(spComp, "grow, push");

        JPanel respCard = new JPanel(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[pref!]8[0, grow, fill]"));
        respCard.setMinimumSize(new Dimension(0, 0));
        respCard.setBackground(ThemePalette.SURFACE);
        respCard.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        respCard.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));
        JLabel lbRespTitle = new JLabel("Daftar Responden Anonim Tersimpan");
        lbRespTitle.setForeground(ThemePalette.ACCENT_NAVY);
        lbRespTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 14");

        TableStyleUtil.applyDefaultStyle(respondentTable);
        respondentTable.getColumnModel().getColumn(0).setPreferredWidth(140);
        respondentTable.getColumnModel().getColumn(1).setPreferredWidth(100);
        respondentTable.getColumnModel().getColumn(2).setPreferredWidth(150);
        respondentTable.getColumnModel().getColumn(1).setCellRenderer(new StatusBadgeRenderer());
        JScrollPane spResp = new JScrollPane(respondentTable);
        TableStyleUtil.styleScrollPane(spResp);
        respCard.add(lbRespTitle, "wmin 0, growx");
        respCard.add(spResp, "grow, push");

        rightCol.add(compCard, "grow, push");
        rightCol.add(respCard, "grow, push");

        split.add(leftForm, "grow, push");
        split.add(rightCol, "grow, push");
        return split;
    }

    @Override
    public void formOpen() {
        loadData();
    }

    private void loadData() {
        unitCombo.removeAllItems();
        for (ServiceUnit unit : ServiceRegistry.getInstance().getMasterDataService().listActiveUnits()) {
            unitCombo.addItem(unit);
        }

        EvaluationPeriod active = SessionContext.getActivePeriod();
        if (active == null) {
            lbPeriodSummary.setText("Periode: Belum ada periode evaluasi");
            btnSaveManual.setEnabled(false);
            btnImport.setEnabled(false);
            btnCalculate.setEnabled(false);
            btnClearData.setEnabled(false);
            return;
        }

        boolean editable = !active.isFinal();
        lbPeriodSummary.setText("Periode Aktif: " + active.periodCode() + " - " + active.periodName()
                + " [" + active.status().getCode() + "]");
        btnSaveManual.setEnabled(editable);
        btnImport.setEnabled(editable);
        btnClearData.setEnabled(editable);
        btnCalculate.setEnabled(editable);

        EvaluationService service = ServiceRegistry.getInstance().getEvaluationService();
        List<UnitCompletenessSummary> summaries = service.getUnitCompleteness(active.id());
        unitCompletenessModel.setRowCount(0);
        int completeCount = 0;
        for (UnitCompletenessSummary s : summaries) {
            if (s.isComplete()) completeCount++;
            unitCompletenessModel.addRow(new Object[]{
                    s.unitCode(),
                    s.unitName(),
                    s.respondentCount(),
                    s.isComplete() ? "Lengkap" : "Belum Lengkap"
            });
        }
        lbCompletenessBadge.setText("Kelengkapan Unit: " + completeCount + "/" + summaries.size() + " (Min. 1 responden)");

        List<SurveyRespondent> respondents = service.listRespondents(active.id());
        respondentModel.setRowCount(0);
        for (SurveyRespondent r : respondents) {
            respondentModel.addRow(new Object[]{
                    r.respondentCode(),
                    r.sourceType().getCode(),
                    TS_FMT.format(r.submittedAt())
            });
        }
    }

    private void handleSaveManual() {
        EvaluationPeriod active = SessionContext.getActivePeriod();
        if (active == null) return;
        ServiceUnit selectedUnit = (ServiceUnit) unitCombo.getSelectedItem();
        if (selectedUnit == null) {
            AlertUtils.toastError(this, "Belum ada unit pelayanan aktif.");
            return;
        }
        int[] scores = new int[5];
        for (int i = 0; i < 5; i++) {
            scores[i] = (Integer) scoreSpinners[i].getValue();
        }
        try {
            ServiceRegistry.getInstance().getEvaluationService().saveManualRespondentScores(
                    active.id(), txtRespondentCode.getText(), selectedUnit.id(), scores);
            AlertUtils.toastSuccess(this, "Skor responden " + txtRespondentCode.getText().trim().toUpperCase()
                    + " pada unit " + selectedUnit.code() + " berhasil disimpan.");
            loadData();
        } catch (ValidationException ex) {
            AlertUtils.toastError(this, ex.getMessage());
        }
    }

    private void downloadTemplate(boolean xlsx) {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File(xlsx ? "templat_kuesioner_grandwhiz.xlsx" : "templat_kuesioner_grandwhiz.csv"));
        chooser.setFileFilter(new FileNameExtensionFilter(
                xlsx ? "Excel Workbook (*.xlsx)" : "CSV File (*.csv)", xlsx ? "xlsx" : "csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath();
        String expectedExt = xlsx ? ".xlsx" : ".csv";
        if (!target.getFileName().toString().toLowerCase().endsWith(expectedExt)) {
            target = Path.of(target.toString() + expectedExt);
        }
        try {
            List<ServiceUnit> activeUnits = ServiceRegistry.getInstance().getMasterDataService().listActiveUnits();
            if (xlsx) {
                ServiceRegistry.getInstance().getImportParserService().writeTemplateXlsx(target, activeUnits);
            } else {
                ServiceRegistry.getInstance().getImportParserService().writeTemplateCsv(target, activeUnits);
            }
            AlertUtils.toastSuccess(this, "Templat berhasil disimpan ke " + target.getFileName());
        } catch (Exception ex) {
            AlertUtils.toastError(this, "Gagal menyimpan templat: " + ex.getMessage());
        }
    }

    private void openImportModal() {
        EvaluationPeriod active = SessionContext.getActivePeriod();
        if (active == null) return;
        ImportDialog dialog = new ImportDialog(active, this::loadData);
        ModalDialog.showModal(
                NavigationManager.getMainFrame(),
                new ModalBorder(dialog, "Impor Berkas Kuesioner (.csv / .xlsx)", ModalBorder.DEFAULT_OPTION, null),
                AlertUtils.defaultOption());
    }

    private void handleClearSurveyData() {
        EvaluationPeriod active = SessionContext.getActivePeriod();
        if (active == null) return;
        AlertUtils.confirmDanger(
                NavigationManager.getMainFrame(),
                "Reset Data Kuesioner Draft",
                "Hapus seluruh data responden dan skor pada periode draf " + active.periodCode() + "?",
                () -> {
                    try {
                        ServiceRegistry.getInstance().getEvaluationService().clearPeriodSurveyData(active.id());
                        AlertUtils.toastSuccess(this, "Data survei periode " + active.periodCode() + " berhasil direset.");
                        loadData();
                    } catch (ValidationException ex) {
                        AlertUtils.toastError(this, ex.getMessage());
                    }
                });
    }

    private void handleCalculateNow() {
        EvaluationPeriod active = SessionContext.getActivePeriod();
        if (active == null) return;
        try {
            ServiceRegistry.getInstance().getEvaluationService().executeCalculation(
                    active.id(), false, "Perhitungan dari layar Input & Impor");
            AlertUtils.toastSuccess(this, "Perhitungan penilaian layanan selesai.");
            NavigationManager.showForm(CalculationPanel.class);
        } catch (ValidationException ex) {
            AlertUtils.toastError(this, ex.getMessage());
        }
    }

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(ThemePalette.TEXT_PRIMARY);
        l.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        return l;
    }
}
