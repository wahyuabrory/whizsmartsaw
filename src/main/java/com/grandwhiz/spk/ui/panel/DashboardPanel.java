package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.SawCalculationDetail;
import com.grandwhiz.spk.model.SmartSawOutput;
import com.grandwhiz.spk.service.EvaluationService;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.EmptyStatePanel;
import com.grandwhiz.spk.ui.component.KpiCard;
import com.grandwhiz.spk.ui.component.NumericCellRenderer;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.RoundedAccentBorder;
import com.grandwhiz.spk.ui.component.ServiceScoreChartPanel;
import com.grandwhiz.spk.ui.component.StatusBadgeRenderer;
import com.grandwhiz.spk.ui.component.TableStyleUtil;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.grandwhiz.spk.util.SessionContext;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;

/**
 * Layar 2 sesuai wireframe Gambar 4.11: Dashboard Ringkasan Evaluasi (4 KpiCard, grafik batang 55%,
 * kartu Prioritas Utama Perbaikan & tabel ringkasan peringkat 45%).
 */
public class DashboardPanel extends BaseForm {

    private final KpiCard cardPeriod = new KpiCard("Periode Evaluasi", "kriteria.svg", ThemePalette.ACCENT_NAVY);
    private final KpiCard cardBest = new KpiCard("Layanan Unggulan (#1)", "ranking.svg", ThemePalette.ACCENT_NAVY);
    private final KpiCard cardWorst = new KpiCard("Prioritas Perbaikan", "attention.svg", ThemePalette.BLUE_INTERACTIVE);
    private final KpiCard cardAvg = new KpiCard("Rata-Rata Skor", "ok.svg", ThemePalette.ACCENT_NAVY);

    private final ServiceScoreChartPanel chartPanel = new ServiceScoreChartPanel();
    private final JLabel lbPriorityUnit = new JLabel("-");
    private final JLabel lbPriorityDetail = new JLabel("-");
    private final DefaultTableModel summaryModel = new DefaultTableModel(
            new Object[]{"Rank", "Kode", "Unit Layanan", "Skor", "Mutu"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable summaryTable = new JTable(summaryModel);

    private final JPanel contentHolder = new JPanel(new BorderLayout());
    private final JPanel dataView = new JPanel(new MigLayout("wrap, fill, insets 0", "[0, grow, fill]", "[pref!]12[0, grow, fill]"));
    private EmptyStatePanel emptyState;

    public DashboardPanel() {
        setLayout(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[pref!]12[0, grow, fill]"));
        setBackground(ThemePalette.CANVAS);

        add(new PageHeaderPanel("Dashboard Ringkasan Evaluasi", "MAIN > Dashboard", "dashboard.svg"), "growx");
        buildDataView();
        contentHolder.setOpaque(false);
        add(contentHolder, "grow, push");

        subscribeEvent(EventType.PERIOD_CHANGED, e -> loadDashboardData());
        subscribeEvent(EventType.CALCULATION_UPDATED, e -> loadDashboardData());
        subscribeEvent(EventType.SCORES_UPDATED, e -> loadDashboardData());
        subscribeEvent(EventType.ALTERNATIVES_UPDATED, e -> loadDashboardData());
    }

    private void buildDataView() {
        JPanel kpiRow = new JPanel(new MigLayout("fillx, insets 0, gap 12", "[0, grow, fill][0, grow, fill][0, grow, fill][0, grow, fill]", "[fill]"));
        kpiRow.setOpaque(false);
        kpiRow.add(cardPeriod);
        kpiRow.add(cardBest);
        kpiRow.add(cardWorst);
        kpiRow.add(cardAvg);
        dataView.setOpaque(false);
        dataView.add(kpiRow, "growx");

        JPanel lower = new JPanel(new MigLayout("fill, insets 0, gap 12", "[0, grow 55, fill][0, grow 45, fill]", "[0, grow, fill]"));
        lower.setOpaque(false);

        JPanel rightCol = new JPanel(new MigLayout("wrap, fill, insets 0, gap 12", "[0, grow, fill]", "[pref!][0, grow, fill]"));
        rightCol.setMinimumSize(new Dimension(0, 0));
        rightCol.setOpaque(false);

        JPanel priorityCard = new JPanel(new MigLayout("wrap, fillx, insets 14 16 14 16", "[0, grow, fill]", "[]6[]12[]"));
        priorityCard.setMinimumSize(new Dimension(0, 0));
        priorityCard.setBackground(ThemePalette.SURFACE);
        priorityCard.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        priorityCard.setBorder(new RoundedAccentBorder());

        JLabel lbPrioHeader = new JLabel("Prioritas Utama Perbaikan Layanan");
        lbPrioHeader.setForeground(ThemePalette.ACCENT_NAVY);
        lbPrioHeader.putClientProperty(FlatClientProperties.STYLE, "font:bold 14");

        lbPriorityUnit.setForeground(ThemePalette.TEXT_PRIMARY);
        lbPriorityUnit.putClientProperty(FlatClientProperties.STYLE, "font:bold 14");
        lbPriorityDetail.setForeground(ThemePalette.TEXT_SECONDARY);
        lbPriorityDetail.putClientProperty(FlatClientProperties.STYLE, "font:12");

        JButton btnOpenCalc = new JButton("Lihat Rincian Perhitungan");
        btnOpenCalc.setMinimumSize(new Dimension(0, 36));
        btnOpenCalc.setPreferredSize(new Dimension(0, 36));
        btnOpenCalc.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#01305C;borderWidth:1;font:bold 12;arc:8");
        btnOpenCalc.addActionListener(e -> NavigationManager.showForm(CalculationPanel.class));

        priorityCard.add(lbPrioHeader, "wmin 0, growx");
        priorityCard.add(lbPriorityUnit, "wmin 0, growx");
        priorityCard.add(lbPriorityDetail, "wmin 0, growx");
        priorityCard.add(btnOpenCalc, "wmin 0, growx");

        JPanel tableCard = new JPanel(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[pref!]8[0, grow, fill]"));
        tableCard.setMinimumSize(new Dimension(0, 0));
        tableCard.setBackground(ThemePalette.SURFACE);
        tableCard.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        tableCard.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        JLabel lbRankTitle = new JLabel("Ringkasan Peringkat Layanan");
        lbRankTitle.setForeground(ThemePalette.ACCENT_NAVY);
        lbRankTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 14");

        TableStyleUtil.applyDefaultStyle(summaryTable);
        summaryTable.getColumnModel().getColumn(0).setPreferredWidth(54);
        summaryTable.getColumnModel().getColumn(0).setMinWidth(46);
        summaryTable.getColumnModel().getColumn(1).setPreferredWidth(54);
        summaryTable.getColumnModel().getColumn(1).setMinWidth(46);
        summaryTable.getColumnModel().getColumn(2).setPreferredWidth(150);
        summaryTable.getColumnModel().getColumn(3).setPreferredWidth(72);
        summaryTable.getColumnModel().getColumn(3).setMinWidth(60);
        summaryTable.getColumnModel().getColumn(4).setPreferredWidth(112);
        summaryTable.getColumnModel().getColumn(4).setMinWidth(96);
        summaryTable.setRowHeight(32);
        summaryTable.getColumnModel().getColumn(3).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.DECIMAL_4));
        summaryTable.getColumnModel().getColumn(4).setCellRenderer(new StatusBadgeRenderer());

        JScrollPane scroll = new JScrollPane(summaryTable);
        TableStyleUtil.styleScrollPane(scroll);
        tableCard.add(lbRankTitle, "wmin 0, growx");
        tableCard.add(scroll, "grow, push");

        rightCol.add(priorityCard, "growx");
        rightCol.add(tableCard, "grow, push");

        lower.add(chartPanel, "grow, push");
        lower.add(rightCol, "grow, push");
        dataView.add(lower, "grow, push");

        boolean isAdmin = SessionContext.getCurrentUser() != null && SessionContext.getCurrentUser().role().isAdmin();
        emptyState = new EmptyStatePanel(
                "ranking.svg",
                "Hasil Penilaian Belum Tersedia",
                "Belum ada hasil penilaian pada periode ini. Lengkapi bobot kriteria dan data kuesioner lalu jalankan penilaian.",
                isAdmin ? "Buka Input & Impor Kuesioner" : null,
                isAdmin ? () -> NavigationManager.showForm(SurveyInputPanel.class) : null);
    }

    @Override
    public void formOpen() {
        loadDashboardData();
    }

    private void loadDashboardData() {
        EvaluationPeriod active = SessionContext.getActivePeriod();
        EvaluationService service = ServiceRegistry.getInstance().getEvaluationService();
        if (active == null) {
            cardPeriod.setData("-", "Belum ada periode");
            showEmpty("Pilih atau buat periode evaluasi terlebih dahulu.");
            return;
        }

        int respCount = service.countRespondents(active.id());
        cardPeriod.setData(active.periodCode(), active.status().getCode() + " | " + respCount + " Responden");

        Optional<SmartSawOutput> outputOpt = service.loadStoredOutput(active.id());
        if (outputOpt.isEmpty() || outputOpt.get().rankedDetails().isEmpty()) {
            cardBest.setData("-", "Menunggu penilaian");
            cardWorst.setData("-", "Menunggu penilaian");
            cardAvg.setData("-", "Belum tersedia");
            showEmpty("Periode " + active.periodCode() + " belum memiliki hasil penilaian tersimpan.");
            return;
        }

        SmartSawOutput out = outputOpt.get();
        SawCalculationDetail top = out.getTopRanked();
        SawCalculationDetail bottom = out.getBottomRanked();

        cardBest.setData(top.unitCode() + " (" + NumberFormatUtil.formatDecimal4(top.preferenceScore()) + ")",
                top.unitNameSnapshot() + " [" + top.qualityCategory() + "]");
        cardWorst.setData(bottom.unitCode() + " (Aspek " + bottom.weakestCriteriaCode() + ")",
                bottom.unitNameSnapshot() + " [" + bottom.qualityCategory() + "]");
        cardAvg.setData(NumberFormatUtil.formatDecimal4(out.averagePreferenceScore()),
                out.rankedDetails().size() + " Unit Aktif Dievaluasi");

        lbPriorityUnit.setText("#" + bottom.rankPosition() + " " + bottom.unitCode() + " - " + bottom.unitNameSnapshot());
        lbPriorityDetail.setText("Skor Akhir = " + NumberFormatUtil.formatDecimal4(bottom.preferenceScore())
                + " | Mutu: " + bottom.qualityCategory()
                + " | Aspek Terlemah: " + bottom.weakestCriteriaCode());

        chartPanel.setOutput(out);
        summaryModel.setRowCount(0);
        for (SawCalculationDetail d : out.rankedDetails()) {
            summaryModel.addRow(new Object[]{
                    "#" + d.rankPosition(),
                    d.unitCode(),
                    d.unitNameSnapshot(),
                    d.preferenceScore(),
                    d.qualityCategory()
            });
        }

        contentHolder.removeAll();
        contentHolder.add(dataView, BorderLayout.CENTER);
        contentHolder.revalidate();
        contentHolder.repaint();
    }

    private void showEmpty(String reason) {
        emptyState.setMessageText("Hasil Penilaian Belum Tersedia", reason);
        contentHolder.removeAll();
        contentHolder.add(emptyState, BorderLayout.CENTER);
        contentHolder.revalidate();
        contentHolder.repaint();
    }
}
