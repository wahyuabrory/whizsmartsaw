package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.PeriodWeight;
import com.grandwhiz.spk.model.SawCalculationDetail;
import com.grandwhiz.spk.model.SmartSawOutput;
import com.grandwhiz.spk.service.EvaluationService;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.ContextualPeriodBar;
import com.grandwhiz.spk.ui.component.EmptyStatePanel;
import com.grandwhiz.spk.ui.component.KpiCard;
import com.grandwhiz.spk.ui.component.NumericCellRenderer;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.RoundedStyleUtil;
import com.grandwhiz.spk.ui.component.ServiceScoreChartPanel;
import com.grandwhiz.spk.ui.component.TableStyleUtil;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.grandwhiz.spk.util.SessionContext;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;

/**
 * Layar 2 (Iterasi 2): Dashboard Ringkasan Evaluasi dengan 4 kartu KPI terfokus
 * (Periode Evaluasi, Layanan Unggulan, Layanan Prioritas Perbaikan, Prioritas Aspek Perbaikan),
 * grafik peringkat, serta tabel ringkasan peringkat dan skor rata-rata unit.
 */
public class DashboardPanel extends BaseForm {

    private final ContextualPeriodBar periodBar = new ContextualPeriodBar("Periode Aktif:", this::loadDashboardData);
    private final JLabel lbPeriodModeBadge = new JLabel("Status: -");

    private final KpiCard cardPeriod = new KpiCard("Periode Evaluasi", "kriteria.svg", ThemePalette.ACCENT_NAVY);
    private final KpiCard cardBest = new KpiCard("Layanan Unggulan (#1)", "ranking.svg", ThemePalette.ACCENT_NAVY);
    private final KpiCard cardWorst = new KpiCard("Layanan Prioritas Perbaikan", "attention.svg", ThemePalette.BLUE_INTERACTIVE);
    private final KpiCard cardAspect = new KpiCard("Prioritas Aspek Perbaikan", "process.svg", ThemePalette.BLUE_PRIORITY);

    private final ServiceScoreChartPanel chartPanel = new ServiceScoreChartPanel();
    private final DefaultTableModel summaryModel = nonEditableModel(
            new Object[]{"No", "Kode", "Unit Layanan", "Rerata", "Skor Vi"});
    private final JTable summaryTable = new JTable(summaryModel);

    private final JPanel contentHolder = new JPanel(new BorderLayout());
    private final JPanel dataView = new JPanel(new MigLayout("wrap, fill, insets 0", "[0, grow, fill]", "[pref!]10[0, grow, fill]"));
    private EmptyStatePanel emptyState;

    public DashboardPanel() {
        setLayout(new MigLayout("wrap, fill, insets 12 16 12 16", "[0, grow, fill]", "[pref!]8[pref!]10[0, grow, fill]"));
        setBackground(ThemePalette.CANVAS);

        add(new PageHeaderPanel("Dashboard Ringkasan Evaluasi", "MAIN > Dashboard", "dashboard.svg"), "growx");
        add(buildPeriodControlStrip(), "growx");

        buildDataView();
        contentHolder.setOpaque(false);
        add(contentHolder, "grow, push");

        subscribeEvent(EventType.PERIOD_CHANGED, e -> loadDashboardData());
        subscribeEvent(EventType.CALCULATION_UPDATED, e -> loadDashboardData());
        subscribeEvent(EventType.SCORES_UPDATED, e -> loadDashboardData());
        subscribeEvent(EventType.ALTERNATIVES_UPDATED, e -> loadDashboardData());
        subscribeEvent(EventType.CRITERIA_UPDATED, e -> loadDashboardData());
    }

    private JPanel buildPeriodControlStrip() {
        JPanel strip = new JPanel(new MigLayout("fillx, insets 8 14 8 14", "[0, grow][pref!]", "[center]"));
        strip.setMinimumSize(new Dimension(0, 0));
        RoundedStyleUtil.styleCard(strip);

        RoundedStyleUtil.stylePillBadge(
                lbPeriodModeBadge,
                ThemePalette.BLUE_SUBTLE_BG,
                ThemePalette.ACCENT_NAVY,
                ThemePalette.BORDER_STRONG,
                5,
                12,
                "font:bold 11");

        strip.add(periodBar, "wmin 0, growx");
        strip.add(lbPeriodModeBadge);
        return strip;
    }

    private void buildDataView() {
        JPanel kpiRow = new JPanel(new MigLayout("fillx, insets 0, gap 10", "[0, grow, fill][0, grow, fill][0, grow, fill][0, grow, fill]", "[fill]"));
        kpiRow.setOpaque(false);
        kpiRow.add(cardPeriod);
        kpiRow.add(cardBest);
        kpiRow.add(cardWorst);
        kpiRow.add(cardAspect);
        dataView.setOpaque(false);
        dataView.add(kpiRow, "growx");

        JPanel lower = new JPanel(new MigLayout("fill, insets 0, gap 10", "[0, grow 48, fill][0, grow 52, fill]", "[0, grow, fill]"));
        lower.setOpaque(false);

        JPanel tableCard = new JPanel(new MigLayout("wrap, fill, insets 12 12 12 12", "[0, grow, fill]", "[pref!]8[0, grow, fill]10[pref!]"));
        tableCard.setMinimumSize(new Dimension(0, 0));
        RoundedStyleUtil.styleCard(tableCard);

        JLabel lbRankTitle = new JLabel("Ringkasan Peringkat Layanan");
        lbRankTitle.setForeground(ThemePalette.ACCENT_NAVY);
        lbRankTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 13");

        TableStyleUtil.applyDefaultStyle(summaryTable);
        summaryTable.getColumnModel().getColumn(0).setPreferredWidth(36);
        summaryTable.getColumnModel().getColumn(0).setMinWidth(34);
        summaryTable.getColumnModel().getColumn(0).setMaxWidth(44);
        summaryTable.getColumnModel().getColumn(1).setPreferredWidth(48);
        summaryTable.getColumnModel().getColumn(1).setMinWidth(46);
        summaryTable.getColumnModel().getColumn(1).setMaxWidth(58);
        summaryTable.getColumnModel().getColumn(2).setPreferredWidth(185);
        summaryTable.getColumnModel().getColumn(3).setPreferredWidth(58);
        summaryTable.getColumnModel().getColumn(3).setMinWidth(56);
        summaryTable.getColumnModel().getColumn(3).setMaxWidth(68);
        summaryTable.getColumnModel().getColumn(4).setPreferredWidth(68);
        summaryTable.getColumnModel().getColumn(4).setMinWidth(66);
        summaryTable.getColumnModel().getColumn(4).setMaxWidth(80);
        summaryTable.setRowHeight(36);
        summaryTable.getColumnModel().getColumn(2).setCellRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                String raw = value == null ? "" : value.toString();
                String safe = raw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                        table, "<html><body style='width:100%;font-size:10.5pt;line-height:1.05;'>" + safe + "</body></html>",
                        isSelected, hasFocus, row, column);
                lbl.setVerticalAlignment(SwingConstants.CENTER);
                lbl.setBorder(BorderFactory.createEmptyBorder(1, 6, 1, 6));
                return lbl;
            }
        });
        summaryTable.getColumnModel().getColumn(3).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.SCORE_2));
        summaryTable.getColumnModel().getColumn(4).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.DECIMAL_4));
        TableStyleUtil.setColumnAlignment(summaryTable, SwingConstants.CENTER, 0, 1);

        JScrollPane scroll = new JScrollPane(summaryTable);
        TableStyleUtil.styleScrollPane(scroll);

        JButton btnOpenCalc = new JButton("Lihat Rincian Perhitungan");
        btnOpenCalc.setMinimumSize(new Dimension(0, 34));
        btnOpenCalc.setPreferredSize(new Dimension(0, 34));
        btnOpenCalc.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:10;borderWidth:0");
        btnOpenCalc.addActionListener(e -> NavigationManager.showForm(CalculationPanel.class));

        tableCard.add(lbRankTitle, "wmin 0, growx");
        tableCard.add(scroll, "grow, push");
        tableCard.add(btnOpenCalc, "wmin 0, growx");

        lower.add(chartPanel, "grow, push");
        lower.add(tableCard, "grow, push");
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
        EvaluationPeriod active = periodBar.reloadAndSyncSelection();
        EvaluationService service = ServiceRegistry.getInstance().getEvaluationService();
        if (active == null) {
            lbPeriodModeBadge.setText("Status: Belum ada periode");
            cardPeriod.setData("-", "Belum ada periode");
            showEmpty("Pilih atau buat periode evaluasi terlebih dahulu.");
            return;
        }

        int respCount = service.countRespondents(active.id());
        lbPeriodModeBadge.setText("Status: " + active.status().getCode() + " | " + respCount + " Responden");
        cardPeriod.setData(active.periodCode(), active.status().getCode() + " | " + respCount + " Responden");

        Optional<SmartSawOutput> outputOpt = service.loadStoredOutput(active.id());
        if (outputOpt.isEmpty() || outputOpt.get().rankedDetails().isEmpty()) {
            cardBest.setData("-", "Menunggu penilaian");
            cardWorst.setData("-", "Menunggu penilaian");
            cardAspect.setData("-", "Belum tersedia");
            showEmpty("Periode " + active.periodCode() + " belum memiliki hasil penilaian tersimpan.");
            return;
        }

        SmartSawOutput out = outputOpt.get();
        SawCalculationDetail top = out.getTopRanked();
        SawCalculationDetail bottom = out.getBottomRanked();

        cardBest.setData(top.unitCode() + " (" + NumberFormatUtil.formatDecimal4(top.preferenceScore()) + ")",
                top.unitNameSnapshot());
        cardWorst.setData(bottom.unitCode() + " (" + NumberFormatUtil.formatDecimal4(bottom.preferenceScore()) + ")",
                bottom.unitNameSnapshot());

        PriorityAspectSummary dominantAspect = resolveDominantWeakestAspect(out);
        cardAspect.setData(
                dominantAspect.code() + " (" + dominantAspect.affectedUnits() + "/" + out.rankedDetails().size() + " Unit)",
                dominantAspect.name());

        chartPanel.setOutput(out);
        summaryModel.setRowCount(0);
        for (SawCalculationDetail d : out.rankedDetails()) {
            summaryModel.addRow(new Object[]{
                    "#" + d.rankPosition(),
                    d.unitCode(),
                    d.unitNameSnapshot(),
                    d.rawMeanXij(),
                    d.preferenceScore()
            });
        }

        contentHolder.removeAll();
        contentHolder.add(dataView, BorderLayout.CENTER);
        contentHolder.revalidate();
        contentHolder.repaint();
    }

    private static PriorityAspectSummary resolveDominantWeakestAspect(SmartSawOutput out) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (SawCalculationDetail d : out.rankedDetails()) {
            String code = d.weakestCriteriaCode();
            if (code != null && !code.isBlank()) {
                counts.merge(code, 1, Integer::sum);
            }
        }
        Map<String, PeriodWeight> byCode = new LinkedHashMap<>();
        for (PeriodWeight pw : out.weights()) {
            byCode.put(pw.criteriaCode(), pw);
        }

        String bestCode = out.getBottomRanked() != null ? out.getBottomRanked().weakestCriteriaCode() : "-";
        int bestCount = 0;
        double bestWeight = -1.0;
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            double weight = byCode.containsKey(entry.getKey()) ? byCode.get(entry.getKey()).normalizedWeight() : 0.0;
            if (entry.getValue() > bestCount || (entry.getValue() == bestCount && weight > bestWeight)) {
                bestCode = entry.getKey();
                bestCount = entry.getValue();
                bestWeight = weight;
            }
        }
        String name = byCode.containsKey(bestCode) ? byCode.get(bestCode).criteriaName() : bestCode;
        return new PriorityAspectSummary(bestCode, name, bestCount);
    }

    private record PriorityAspectSummary(String code, String name, int affectedUnits) {
    }

    private void showEmpty(String reason) {
        emptyState.setMessageText("Hasil Penilaian Belum Tersedia", reason);
        contentHolder.removeAll();
        contentHolder.add(emptyState, BorderLayout.CENTER);
        contentHolder.revalidate();
        contentHolder.repaint();
    }
}
