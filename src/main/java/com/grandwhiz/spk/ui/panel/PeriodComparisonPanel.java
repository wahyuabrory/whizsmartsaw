package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.PeriodComparisonRow;
import com.grandwhiz.spk.service.EvaluationService;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.EmptyStatePanel;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.StatusBadgeRenderer;
import com.grandwhiz.spk.ui.component.TableStyleUtil;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.grandwhiz.spk.util.ValidationException;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;

/**
 * Halaman mandiri REPORT > Perbandingan Periode (Iterasi 2: EV-05, EV-07, EV-09).
 * Menampilkan empty state informatif apabila jumlah periode berstatus FINAL kurang dari dua.
 */
public class PeriodComparisonPanel extends BaseForm {

    private final JComboBox<EvaluationPeriod> cmpPeriodOne = new JComboBox<>();
    private final JComboBox<EvaluationPeriod> cmpPeriodTwo = new JComboBox<>();
    private final JButton btnCompare = new JButton("Bandingkan");

    private final DefaultTableModel compareModel = nonEditableModel(
            new Object[]{"Kode", "Unit Pelayanan Hotel", "Skor Periode 1", "Skor Periode 2", "Selisih Skor", "Tren Rank"});
    private final JTable compareTable = new JTable(compareModel);

    private final JPanel bodyHolder = new JPanel(new BorderLayout());
    private final JPanel tableCard = new JPanel(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[pref!]10[0, grow, fill]"));
    private final EmptyStatePanel emptyState;

    public PeriodComparisonPanel() {
        setLayout(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[pref!]10[pref!]12[0, grow, fill]"));
        setBackground(ThemePalette.CANVAS);

        add(new PageHeaderPanel(
                "Perbandingan Hasil Antarperiode Selesai (FINAL)",
                "REPORT > Perbandingan Periode",
                "report.svg"), "growx");
        add(buildFilterBar(), "growx");

        buildTableCard();
        emptyState = new EmptyStatePanel(
                "report.svg",
                "Perbandingan Periode Belum Tersedia",
                "",
                "Buka Halaman Hasil Penilaian",
                () -> NavigationManager.showForm(CalculationPanel.class));

        bodyHolder.setOpaque(false);
        add(bodyHolder, "grow, push");

        subscribeEvent(EventType.PERIOD_CHANGED, e -> loadData());
        subscribeEvent(EventType.CALCULATION_UPDATED, e -> loadData());
    }

    private JPanel buildFilterBar() {
        JPanel bar = new JPanel(new MigLayout("fillx, insets 10 16 10 16", "[pref!]6[0, grow]10[pref!]6[0, grow]10[pref!]", "[center]"));
        bar.setMinimumSize(new Dimension(0, 0));
        bar.setBackground(ThemePalette.SURFACE);
        bar.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        bar.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        JLabel l1 = labelBold("Periode 1 (FINAL):");
        JLabel l2 = labelBold("Periode 2 (FINAL):");
        cmpPeriodOne.setMinimumSize(new Dimension(0, 34));
        cmpPeriodOne.setPreferredSize(new Dimension(180, 34));
        cmpPeriodTwo.setMinimumSize(new Dimension(0, 34));
        cmpPeriodTwo.setPreferredSize(new Dimension(180, 34));

        btnCompare.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:8;borderWidth:0;margin:7,16,7,16");
        btnCompare.addActionListener(e -> runPeriodComparison(true));

        bar.add(l1);
        bar.add(cmpPeriodOne, "wmin 0, growx");
        bar.add(l2);
        bar.add(cmpPeriodTwo, "wmin 0, growx");
        bar.add(btnCompare);
        return bar;
    }

    private void buildTableCard() {
        tableCard.setMinimumSize(new Dimension(0, 0));
        tableCard.setBackground(ThemePalette.SURFACE);
        tableCard.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        tableCard.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        JLabel lbTitle = new JLabel("Tabel Perbandingan Nilai Preferensi dan Tren Peringkat Antarperiode FINAL");
        lbTitle.setForeground(ThemePalette.ACCENT_NAVY);
        lbTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 14");

        TableStyleUtil.applyDefaultStyle(compareTable);
        compareTable.getColumnModel().getColumn(0).setPreferredWidth(68);
        compareTable.getColumnModel().getColumn(1).setPreferredWidth(250);
        compareTable.getColumnModel().getColumn(2).setPreferredWidth(135);
        compareTable.getColumnModel().getColumn(3).setPreferredWidth(135);
        compareTable.getColumnModel().getColumn(4).setPreferredWidth(115);
        compareTable.getColumnModel().getColumn(5).setPreferredWidth(110);

        compareTable.getColumnModel().getColumn(5).setCellRenderer(new StatusBadgeRenderer());
        TableStyleUtil.setColumnAlignment(compareTable, SwingConstants.CENTER, 0);
        TableStyleUtil.setColumnAlignment(compareTable, SwingConstants.RIGHT, 2, 3, 4);

        JScrollPane sp = new JScrollPane(compareTable);
        TableStyleUtil.styleScrollPane(sp);
        tableCard.add(lbTitle, "wmin 0, growx");
        tableCard.add(sp, "grow, push");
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

        if (finals.size() < 2) {
            cmpPeriodOne.setEnabled(false);
            cmpPeriodTwo.setEnabled(false);
            btnCompare.setEnabled(false);
            compareModel.setRowCount(0);
            emptyState.setMessageText(
                    "Perbandingan Periode Belum Tersedia",
                    "");
            bodyHolder.removeAll();
            bodyHolder.add(emptyState, BorderLayout.CENTER);
            bodyHolder.revalidate();
            bodyHolder.repaint();
            return;
        }

        cmpPeriodOne.setEnabled(true);
        cmpPeriodTwo.setEnabled(true);
        btnCompare.setEnabled(true);
        cmpPeriodOne.setSelectedIndex(1);
        cmpPeriodTwo.setSelectedIndex(0);

        bodyHolder.removeAll();
        bodyHolder.add(tableCard, BorderLayout.CENTER);
        bodyHolder.revalidate();
        bodyHolder.repaint();
        runPeriodComparison(false);
    }

    private void runPeriodComparison(boolean showUserToastOnSamePeriod) {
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
                compareModel.addRow(new Object[]{
                        r.unitCode(), r.unitName(), c1, c2, delta, r.rankTrendText()
                });
            }
        } catch (ValidationException ex) {
            compareModel.setRowCount(0);
            if (showUserToastOnSamePeriod) {
                AlertUtils.toastWarning(this, ex.getMessage());
            }
        }
    }

    private static JLabel labelBold(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(ThemePalette.TEXT_SECONDARY);
        l.putClientProperty(FlatClientProperties.STYLE, "font:bold 12");
        return l;
    }
}
