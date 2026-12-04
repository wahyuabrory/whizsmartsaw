package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.PeriodWeight;
import com.grandwhiz.spk.service.EvaluationService;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.service.SmartSawCalculator;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.ModalBorder;
import com.grandwhiz.spk.ui.component.NumericCellRenderer;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.StatusBadgeRenderer;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.component.TableStyleUtil;
import com.grandwhiz.spk.ui.dialog.PeriodDialog;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.grandwhiz.spk.util.SessionContext;
import com.grandwhiz.spk.util.ValidationException;
import java.awt.Dimension;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.TableModelEvent;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;

/**
 * Layar 4 sesuai wireframe Gambar 4.13: Periode Evaluasi & Pembobotan SMART (w1-w5 skala 1-100).
 */
public class PeriodWeightPanel extends BaseForm {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final DefaultTableModel periodModel = new DefaultTableModel(
            new Object[]{"ID", "Kode Periode", "Nama Periode Evaluasi", "Rentang Tanggal", "Jml Responden", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable periodTable = new JTable(periodModel);

    private boolean periodEditable = true;
    private boolean updatingWeightsTable = false;

    private final DefaultTableModel weightModel = new DefaultTableModel(
            new Object[]{"Kode", "Kriteria Penilaian", "Sifat Penilaian", "Bobot Prioritas (1-100)", "Proporsi Bobot"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return periodEditable && column == 3;
        }
    };
    private final JTable weightTable = new JTable(weightModel);
    private final JLabel lbWeightTitle = new JLabel("Pengaturan Bobot Kriteria Penilaian");
    private final JLabel lbWeightTotal = new JLabel("Total Nilai Bobot = 0 | Total Proporsi = 0.0000");
    private final JButton btnSaveWeights = new JButton("Simpan Bobot");

    private List<EvaluationPeriod> periods = List.of();
    private List<PeriodWeight> currentWeights = List.of();

    public PeriodWeightPanel() {
        setLayout(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[pref!]12[0, grow 46, fill]12[0, grow 54, fill]"));
        setBackground(ThemePalette.CANVAS);

        add(new PageHeaderPanel(
                "Periode Evaluasi & Pengaturan Bobot",
                "MASTER > Periode & Bobot Kriteria",
                "weight.svg"), "growx");

        add(buildPeriodCard(), "grow, push");
        add(buildWeightCard(), "grow, push");

        subscribeEvent(EventType.PERIOD_CHANGED, e -> loadData());
        subscribeEvent(EventType.SCORES_UPDATED, e -> loadData());
    }

    private JPanel buildPeriodCard() {
        JPanel card = new JPanel(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[pref!]10[0, grow, fill]"));
        card.setMinimumSize(new Dimension(0, 0));
        card.setBackground(ThemePalette.SURFACE);
        card.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        card.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        JPanel top = new JPanel(new MigLayout("fillx, novisualpadding, insets 0", "[0, grow][0:pref:pref]6[0:pref:pref]6[0:pref:pref]", "[center]"));
        top.setMinimumSize(new Dimension(0, 0));
        top.setOpaque(false);
        JLabel lbTitle = new JLabel("Daftar Periode Evaluasi (Draft / Final)");
        lbTitle.setForeground(ThemePalette.ACCENT_NAVY);
        lbTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 14");

        JButton btnNew = new JButton("Periode Baru");
        btnNew.setIcon(SvgIconUtil.white("add_white.svg", 14));
        btnNew.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:8;borderWidth:0;margin:6,12,6,12");
        btnNew.addActionListener(e -> openPeriodDialog(null));

        JButton btnEdit = new JButton("Ubah Periode");
        btnEdit.setIcon(SvgIconUtil.navy("edit.svg", 14));
        btnEdit.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8;margin:6,12,6,12");
        btnEdit.addActionListener(e -> {
            EvaluationPeriod sel = getSelectedTablePeriod();
            if (sel == null) {
                AlertUtils.toastWarning(this, "Pilih satu periode pada tabel.");
                return;
            }
            if (sel.isFinal()) {
                AlertUtils.toastWarning(this, "Periode berstatus FINAL terkunci dan tidak dapat diubah.");
                return;
            }
            openPeriodDialog(sel);
        });

        JButton btnActivate = new JButton("Aktifkan Periode");
        btnActivate.setIcon(SvgIconUtil.navy("check.svg", 14));
        btnActivate.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#01305C;borderWidth:1;font:bold 12;arc:8;margin:6,12,6,12");
        btnActivate.addActionListener(e -> {
            EvaluationPeriod sel = getSelectedTablePeriod();
            if (sel == null) {
                AlertUtils.toastWarning(this, "Pilih periode yang ingin diaktifkan.");
                return;
            }
            NavigationManager.refreshPeriodsAndSelect(sel.id());
            AlertUtils.toastSuccess(this, "Periode aktif diatur ke " + sel.periodCode() + ".");
        });

        top.add(lbTitle, "wmin 0, growx");
        top.add(btnNew);
        top.add(btnEdit);
        top.add(btnActivate);
        card.add(top, "growx");

        TableStyleUtil.applyDefaultStyle(periodTable);
        periodTable.getColumnModel().getColumn(0).setMinWidth(0);
        periodTable.getColumnModel().getColumn(0).setMaxWidth(0);
        periodTable.getColumnModel().getColumn(0).setWidth(0);
        periodTable.getColumnModel().getColumn(1).setPreferredWidth(110);
        periodTable.getColumnModel().getColumn(2).setPreferredWidth(260);
        periodTable.getColumnModel().getColumn(3).setPreferredWidth(170);
        periodTable.getColumnModel().getColumn(4).setPreferredWidth(100);
        periodTable.getColumnModel().getColumn(5).setPreferredWidth(110);
        periodTable.getColumnModel().getColumn(4).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.INTEGER));
        periodTable.getColumnModel().getColumn(5).setCellRenderer(new StatusBadgeRenderer());

        periodTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                EvaluationPeriod sel = getSelectedTablePeriod();
                if (sel != null) {
                    loadWeightsForPeriod(sel);
                }
            }
        });

        JScrollPane sp = new JScrollPane(periodTable);
        TableStyleUtil.styleScrollPane(sp);
        card.add(sp, "grow, push");
        return card;
    }

    private JPanel buildWeightCard() {
        JPanel card = new JPanel(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[pref!]2[pref!]10[0, grow, fill]10[pref!]"));
        card.setMinimumSize(new Dimension(0, 0));
        card.setBackground(ThemePalette.SURFACE);
        card.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        card.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        lbWeightTitle.setForeground(ThemePalette.ACCENT_NAVY);
        lbWeightTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 14");

        JLabel lbHint = new JLabel("Petunjuk: Klik kolom 'Bobot Prioritas (1-100)' untuk mengatur tingkat kepentingan tiap kriteria. Proporsi bobot otomatis menyesuaikan.");
        lbHint.setForeground(ThemePalette.TEXT_SECONDARY);
        lbHint.putClientProperty(FlatClientProperties.STYLE, "font:12");

        TableStyleUtil.applyDefaultStyle(weightTable);
        weightTable.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        weightTable.getColumnModel().getColumn(0).setPreferredWidth(70);
        weightTable.getColumnModel().getColumn(1).setPreferredWidth(270);
        weightTable.getColumnModel().getColumn(2).setPreferredWidth(130);
        weightTable.getColumnModel().getColumn(3).setPreferredWidth(160);
        weightTable.getColumnModel().getColumn(4).setPreferredWidth(180);
        weightTable.getColumnModel().getColumn(2).setCellRenderer(new StatusBadgeRenderer());
        weightTable.getColumnModel().getColumn(3).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.INTEGER));
        weightTable.getColumnModel().getColumn(4).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.DECIMAL_4));

        JTextField editorField = new JTextField();
        editorField.setHorizontalAlignment(JTextField.RIGHT);
        weightTable.getColumnModel().getColumn(3).setCellEditor(new DefaultCellEditor(editorField));

        weightModel.addTableModelListener(e -> {
            if (!updatingWeightsTable && e.getType() == TableModelEvent.UPDATE && e.getColumn() == 3) {
                recomputeWeightPreview();
            }
        });

        JScrollPane sp = new JScrollPane(weightTable);
        TableStyleUtil.styleScrollPane(sp);

        JPanel footer = new JPanel(new MigLayout("fillx, insets 10 14 10 14", "[0, grow][pref!]", "[center]"));
        footer.setMinimumSize(new Dimension(0, 0));
        footer.setBackground(ThemePalette.BLUE_SUBTLE_BG);
        footer.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER_STRONG, 1, true));

        lbWeightTotal.setForeground(ThemePalette.ACCENT_NAVY);
        lbWeightTotal.putClientProperty(FlatClientProperties.STYLE, "font:bold 13");

        btnSaveWeights.setIcon(SvgIconUtil.white("save_white.svg", 14));
        btnSaveWeights.setPreferredSize(new Dimension(190, 36));
        btnSaveWeights.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:8;borderWidth:0");
        btnSaveWeights.addActionListener(e -> saveWeights());

        footer.add(lbWeightTotal, "wmin 0, growx");
        footer.add(btnSaveWeights);

        card.add(lbWeightTitle, "wmin 0, growx");
        card.add(lbHint, "wmin 0, growx");
        card.add(sp, "grow, push");
        card.add(footer, "growx");
        return card;
    }

    @Override
    public void formOpen() {
        loadData();
    }

    private void loadData() {
        EvaluationService service = ServiceRegistry.getInstance().getEvaluationService();
        periods = service.listAllPeriods();
        periodModel.setRowCount(0);

        EvaluationPeriod active = SessionContext.getActivePeriod();
        int rowToSelect = 0;
        for (int i = 0; i < periods.size(); i++) {
            EvaluationPeriod p = periods.get(i);
            String range = formatRange(p);
            int respCnt = service.countRespondents(p.id());
            periodModel.addRow(new Object[]{
                    p.id(), p.periodCode(), p.periodName(), range, respCnt, p.status().getCode()
            });
            if (active != null && p.id() == active.id()) {
                rowToSelect = i;
            }
        }
        if (!periods.isEmpty()) {
            periodTable.setRowSelectionInterval(rowToSelect, rowToSelect);
            loadWeightsForPeriod(periods.get(rowToSelect));
        }
    }

    private void loadWeightsForPeriod(EvaluationPeriod period) {
        periodEditable = !period.isFinal();
        btnSaveWeights.setEnabled(periodEditable);
        lbWeightTitle.setText("Pengaturan Bobot Kriteria (Periode "
                + period.periodCode() + " [" + period.status().getCode() + "])");

        currentWeights = ServiceRegistry.getInstance().getEvaluationService().listPeriodWeights(period.id());
        updatingWeightsTable = true;
        try {
            weightModel.setRowCount(0);
            for (PeriodWeight w : currentWeights) {
                weightModel.addRow(new Object[]{
                        w.criteriaCode(), w.criteriaName(), "Benefit", w.rawWeight(), w.normalizedWeight()
                });
            }
        } finally {
            updatingWeightsTable = false;
        }
        updateWeightTotalLabel(currentWeights);
    }

    private void recomputeWeightPreview() {
        if (weightModel.getRowCount() != 5 || currentWeights.size() != 5) {
            return;
        }
        int[] raw = new int[5];
        for (int i = 0; i < 5; i++) {
            Object val = weightModel.getValueAt(i, 3);
            try {
                raw[i] = Integer.parseInt(val.toString().trim());
            } catch (Exception ex) {
                lbWeightTotal.setText("Periksa input: Bobot C" + (i + 1) + " harus bilangan bulat 1-100.");
                return;
            }
        }
        try {
            var criteria = ServiceRegistry.getInstance().getMasterDataService().listCriteria();
            EvaluationPeriod sel = getSelectedTablePeriod();
            long pid = sel != null ? sel.id() : 0L;
            List<PeriodWeight> preview = new SmartSawCalculator().normalizeWeights(pid, criteria, raw);
            updatingWeightsTable = true;
            try {
                for (int i = 0; i < 5; i++) {
                    weightModel.setValueAt(preview.get(i).normalizedWeight(), i, 4);
                }
            } finally {
                updatingWeightsTable = false;
            }
            updateWeightTotalLabel(preview);
        } catch (ValidationException ex) {
            lbWeightTotal.setText("Periksa input: " + ex.getMessage());
        }
    }

    private void saveWeights() {
        if (weightTable.isEditing() && weightTable.getCellEditor() != null) {
            weightTable.getCellEditor().stopCellEditing();
        }
        EvaluationPeriod target = getSelectedTablePeriod();
        if (target == null) {
            AlertUtils.toastWarning(this, "Pilih periode terlebih dahulu.");
            return;
        }
        int[] raw = new int[5];
        for (int i = 0; i < 5; i++) {
            try {
                raw[i] = Integer.parseInt(weightModel.getValueAt(i, 3).toString().trim());
            } catch (Exception ex) {
                AlertUtils.toastError(this, "Bobot C" + (i + 1) + " harus bilangan bulat antara 1 sampai 100.");
                return;
            }
        }
        try {
            List<PeriodWeight> saved = ServiceRegistry.getInstance()
                    .getEvaluationService().savePeriodWeights(target.id(), raw);
            loadWeightsForPeriod(target);
            NavigationManager.refreshPeriodsAndSelect(target.id());
            AlertUtils.toastSuccess(this, "Bobot kriteria periode " + target.periodCode() + " berhasil disimpan.");
        } catch (ValidationException ex) {
            AlertUtils.toastError(this, ex.getMessage());
        }
    }

    private void updateWeightTotalLabel(List<PeriodWeight> list) {
        int sumRaw = list.stream().mapToInt(PeriodWeight::rawWeight).sum();
        double sumNorm = list.stream().mapToDouble(PeriodWeight::normalizedWeight).sum();
        lbWeightTotal.setText("Total Nilai Bobot = " + sumRaw
                + " | Total Proporsi = " + NumberFormatUtil.formatDecimal4(sumNorm));
    }

    private EvaluationPeriod getSelectedTablePeriod() {
        int row = periodTable.getSelectedRow();
        if (row < 0) return null;
        long id = ((Number) periodModel.getValueAt(row, 0)).longValue();
        return periods.stream().filter(p -> p.id() == id).findFirst().orElse(null);
    }

    private void openPeriodDialog(EvaluationPeriod existing) {
        PeriodDialog dialog = new PeriodDialog(existing, saved -> NavigationManager.refreshPeriodsAndSelect(saved.id()));
        String title = existing == null ? "Tambah Periode Evaluasi Baru" : "Ubah Periode " + existing.periodCode();
        ModalDialog.showModal(
                NavigationManager.getMainFrame(),
                new ModalBorder(dialog, title, ModalBorder.DEFAULT_OPTION, null),
                AlertUtils.defaultOption());
    }

    private static String formatRange(EvaluationPeriod p) {
        String s = p.startDate() != null ? p.startDate().format(DATE_FMT) : "-";
        String e = p.endDate() != null ? p.endDate().format(DATE_FMT) : "-";
        return s + " s/d " + e;
    }
}
