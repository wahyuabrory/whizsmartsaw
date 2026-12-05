package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.PeriodWeight;
import com.grandwhiz.spk.service.EvaluationService;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.ModalBorder;
import com.grandwhiz.spk.ui.component.NumericCellRenderer;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.StatusBadgeRenderer;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.component.TableStyleUtil;
import com.grandwhiz.spk.ui.dialog.PeriodDialog;
import com.grandwhiz.spk.ui.dialog.PeriodWeightsDialog;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.SessionContext;
import java.awt.Dimension;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;

/**
 * Halaman mandiri MASTER > Periode Evaluasi (Iterasi 2: EV-01, EV-03, EV-07, EV-08).
 * Mengelola periode DRAFT/FINAL dan membuka dialog penyesuaian bobot periode atau salin bobot bawaan.
 */
public class PeriodPanel extends BaseForm {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final DefaultTableModel periodModel = new DefaultTableModel(
            new Object[]{"ID", "Kode Periode", "Nama Periode Evaluasi", "Rentang Tanggal", "Responden", "Status", "Bobot Aktif"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable periodTable = new JTable(periodModel);
    private final JLabel lbSummary = new JLabel("Total Data: 0 periode evaluasi tersimpan");

    private List<EvaluationPeriod> periods = List.of();

    public PeriodPanel() {
        setLayout(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[pref!]12[0, grow, fill]"));
        setBackground(ThemePalette.CANVAS);

        add(new PageHeaderPanel(
                "Manajemen Periode Evaluasi & Penyesuaian Bobot",
                "MASTER > Periode Evaluasi",
                "weight.svg"), "growx");

        JPanel card = new JPanel(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[pref!]10[0, grow, fill]10[pref!]"));
        card.setMinimumSize(new Dimension(0, 0));
        card.setBackground(ThemePalette.SURFACE);
        card.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        card.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        JPanel toolbar = new JPanel(new MigLayout("fillx, novisualpadding, insets 0", "[pref!]6[pref!]6[pref!]6[pref!][0, grow][pref!]", "[center]"));
        toolbar.setOpaque(false);

        JButton btnNew = new JButton("Periode Baru", SvgIconUtil.white("add_white.svg", 14));
        btnNew.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:8;borderWidth:0;margin:7,12,7,12");
        btnNew.addActionListener(e -> openPeriodDialog(null));

        JButton btnEdit = new JButton("Ubah Periode", SvgIconUtil.navy("edit.svg", 14));
        btnEdit.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8;margin:7,12,7,12");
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

        JButton btnWeights = new JButton("Atur Bobot Periode", SvgIconUtil.navy("weight.svg", 14));
        btnWeights.putClientProperty(FlatClientProperties.STYLE,
                "background:#EFF6FF;foreground:#01305C;borderColor:#01305C;borderWidth:1;font:bold 12;arc:8;margin:7,12,7,12");
        btnWeights.addActionListener(e -> openWeightsDialog());

        JButton btnActivate = new JButton("Aktifkan", SvgIconUtil.navy("check.svg", 14));
        btnActivate.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8;margin:7,12,7,12");
        btnActivate.addActionListener(e -> {
            EvaluationPeriod sel = getSelectedTablePeriod();
            if (sel == null) {
                AlertUtils.toastWarning(this, "Pilih periode yang ingin dijadikan aktif.");
                return;
            }
            NavigationManager.refreshPeriodsAndSelect(sel.id());
            AlertUtils.toastSuccess(this, "Periode aktif diatur ke " + sel.periodCode() + ".");
        });

        JLabel lbInheritBadge = new JLabel("Periode Baru Warisi Bobot Bawaan");
        lbInheritBadge.setOpaque(true);
        lbInheritBadge.setBackground(ThemePalette.BLUE_SUBTLE_BG);
        lbInheritBadge.setForeground(ThemePalette.ACCENT_NAVY);
        lbInheritBadge.putClientProperty(FlatClientProperties.STYLE, "font:bold 11;arc:8");
        lbInheritBadge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemePalette.BORDER_STRONG, 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));

        toolbar.add(btnNew);
        toolbar.add(btnEdit);
        toolbar.add(btnWeights);
        toolbar.add(btnActivate);
        toolbar.add(new JLabel(), "growx");
        toolbar.add(lbInheritBadge);
        card.add(toolbar, "growx");

        TableStyleUtil.applyDefaultStyle(periodTable);
        hideColumn(periodTable, 0);
        periodTable.getColumnModel().getColumn(1).setPreferredWidth(110);
        periodTable.getColumnModel().getColumn(2).setPreferredWidth(250);
        periodTable.getColumnModel().getColumn(3).setPreferredWidth(165);
        periodTable.getColumnModel().getColumn(4).setPreferredWidth(90);
        periodTable.getColumnModel().getColumn(5).setPreferredWidth(95);
        periodTable.getColumnModel().getColumn(6).setPreferredWidth(115);

        periodTable.getColumnModel().getColumn(4).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.INTEGER));
        periodTable.getColumnModel().getColumn(5).setCellRenderer(new StatusBadgeRenderer());
        TableStyleUtil.setColumnAlignment(periodTable, SwingConstants.CENTER, 1, 3, 6);

        JScrollPane sp = new JScrollPane(periodTable);
        TableStyleUtil.styleScrollPane(sp);
        card.add(sp, "grow, push");

        JPanel footer = new JPanel(new MigLayout("fillx, insets 8 12 8 12", "[0, grow]", "[center]"));
        footer.setBackground(ThemePalette.BLUE_SUBTLE_BG);
        footer.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER_STRONG, 1, true));
        lbSummary.setForeground(ThemePalette.ACCENT_NAVY);
        lbSummary.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        footer.add(lbSummary, "wmin 0, growx");
        card.add(footer, "growx");

        add(card, "grow, push");

        subscribeEvent(EventType.PERIOD_CHANGED, e -> loadData());
        subscribeEvent(EventType.SCORES_UPDATED, e -> loadData());
        subscribeEvent(EventType.CRITERIA_UPDATED, e -> loadData());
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
        int draftCount = 0;
        for (int i = 0; i < periods.size(); i++) {
            EvaluationPeriod p = periods.get(i);
            if (!p.isFinal()) draftCount++;
            int respCnt = service.countRespondents(p.id());
            periodModel.addRow(new Object[]{
                    p.id(),
                    p.periodCode(),
                    p.periodName(),
                    formatRange(p),
                    respCnt,
                    p.status().getCode(),
                    p.isFinal() ? "Terkunci" : "Waris / Ubah"
            });
            if (active != null && p.id() == active.id()) {
                rowToSelect = i;
            }
        }
        if (!periods.isEmpty()) {
            periodTable.setRowSelectionInterval(rowToSelect, rowToSelect);
        }
        lbSummary.setText("Total Data: " + periods.size() + " periode evaluasi tersimpan ("
                + draftCount + " DRAFT, " + (periods.size() - draftCount) + " FINAL)");
    }

    private EvaluationPeriod getSelectedTablePeriod() {
        int row = periodTable.getSelectedRow();
        if (row < 0) return null;
        long id = ((Number) periodModel.getValueAt(row, 0)).longValue();
        return periods.stream().filter(p -> p.id() == id).findFirst().orElse(null);
    }

    private void openPeriodDialog(EvaluationPeriod existing) {
        PeriodDialog dialog = new PeriodDialog(existing, saved -> {
            NavigationManager.refreshPeriodsAndSelect(saved.id());
            loadData();
        });
        String title = existing == null ? "Tambah Periode Evaluasi Baru" : "Ubah Periode " + existing.periodCode();
        ModalDialog.showModal(
                NavigationManager.getMainFrame(),
                new ModalBorder(dialog, title, ModalBorder.DEFAULT_OPTION, null),
                AlertUtils.defaultOption());
    }

    private void openWeightsDialog() {
        EvaluationPeriod sel = getSelectedTablePeriod();
        if (sel == null) {
            AlertUtils.toastWarning(this, "Pilih salah satu periode pada tabel terlebih dahulu.");
            return;
        }
        List<PeriodWeight> weights = ServiceRegistry.getInstance().getEvaluationService().listPeriodWeights(sel.id());
        PeriodWeightsDialog dialog = new PeriodWeightsDialog(sel, weights, () -> {
            NavigationManager.refreshPeriodsAndSelect(sel.id());
            loadData();
        });
        String title = sel.isFinal()
                ? "Tinjau Bobot Periode FINAL (" + sel.periodCode() + ")"
                : "Atur Bobot Periode DRAFT (" + sel.periodCode() + ")";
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
