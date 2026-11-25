package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.Role;
import com.grandwhiz.spk.model.SmartSawCalculationOutput;
import com.grandwhiz.spk.model.SmartSawCalculationOutput.RankedAlternativeRow;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.EmptyStatePanel;
import com.grandwhiz.spk.ui.component.KpiCard;
import com.grandwhiz.spk.ui.component.NumericCellRenderer;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.ServiceScoreChartPanel;
import com.grandwhiz.spk.ui.component.StatusBadgeRenderer;
import com.grandwhiz.spk.ui.component.TableStyleUtil;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.grandwhiz.spk.util.SessionContext;
import java.awt.CardLayout;
import java.util.List;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;

/**
 * Dashboard ringkasan hasil evaluasi periode aktif (F2, FR-09).
 */
public class DashboardPanel extends BaseForm {

    private static final String CARD_DATA = "DATA";
    private static final String CARD_EMPTY = "EMPTY";

    private CardLayout contentLayout;
    private JPanel bodyContainer;
    private EmptyStatePanel emptyStatePanel;

    private KpiCard kpiPeriod;
    private KpiCard kpiTopService;
    private KpiCard kpiPriorityService;
    private KpiCard kpiAverageScore;

    private ServiceScoreChartPanel chartPanel;
    private JLabel lbPriorityTitle;
    private JTextArea txtPriorityDetail;
    private DefaultTableModel summaryModel;

    public DashboardPanel() {
        init();
        AppEventBus.subscribe(EventType.PERIOD_CHANGED, e -> loadData());
        AppEventBus.subscribe(EventType.CALCULATION_UPDATED, e -> loadData());
    }

    @Override
    public void formOpen() {
        super.formOpen();
        loadData();
    }

    private void init() {
        setBackground(ThemePalette.CANVAS);
        setLayout(new MigLayout("fillx, wrap, insets 14 18 18 18", "[fill]", "[]12[grow,fill]"));

        add(new PageHeaderPanel("dashboard.svg", "Dashboard Ringkasan Evaluasi", "MAIN > Dashboard"));

        contentLayout = new CardLayout();
        bodyContainer = new JPanel(contentLayout);
        bodyContainer.setOpaque(false);

        emptyStatePanel = new EmptyStatePanel(
                "ranking.svg",
                "Belum Ada Hasil Perhitungan SMART-SAW",
                "Periode evaluasi belum memiliki hasil kalkulasi tersimpan. Silakan buat periode dan isi skor kepuasan terlebih dahulu.",
                "Input Skor & Hitung",
                () -> NavigationManager.navigateTo(InputScoresPanel.class));

        bodyContainer.add(createDataView(), CARD_DATA);
        bodyContainer.add(emptyStatePanel, CARD_EMPTY);
        add(bodyContainer, "grow");
    }

    private JScrollPane createDataView() {
        JPanel content = new JPanel(new MigLayout("fillx, wrap, insets 0", "[grow,fill]", "[]14[grow,fill]"));
        content.setOpaque(false);

        JPanel kpiRow = new JPanel(new MigLayout("insets 0, gapx 12", "[grow,fill][grow,fill][grow,fill][grow,fill]", "[]"));
        kpiRow.setOpaque(false);
        kpiPeriod = new KpiCard("Periode Evaluasi", "process.svg", ThemePalette.ACCENT_NAVY);
        kpiTopService = new KpiCard("Layanan Unggulan (Rank 1)", "ranking.svg", ThemePalette.RANK_EXCELLENT_FG);
        kpiPriorityService = new KpiCard("Prioritas Utama Perbaikan", "attention.svg", ThemePalette.RANK_PRIORITY_FG);
        kpiAverageScore = new KpiCard("Rata-rata Skor Preferensi (Vi)", "spk.svg", ThemePalette.GOLD_ACCENT);

        kpiRow.add(kpiPeriod);
        kpiRow.add(kpiTopService);
        kpiRow.add(kpiPriorityService);
        kpiRow.add(kpiAverageScore);

        JPanel lowerSplit = new JPanel(new MigLayout("insets 0, gapx 14", "[55%,grow,fill][45%,grow,fill]", "[grow,fill]"));
        lowerSplit.setOpaque(false);

        JPanel chartCard = new JPanel(new MigLayout("fill, insets 14", "[grow,fill]", "[grow,fill]"));
        chartCard.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");
        chartPanel = new ServiceScoreChartPanel();
        chartCard.add(chartPanel, "grow");

        JPanel rightCol = new JPanel(new MigLayout("fillx, wrap, insets 0", "[grow,fill]", "[]12[grow,fill]"));
        rightCol.setOpaque(false);

        JPanel priorityAlertCard = new JPanel(new MigLayout("fillx, wrap, insets 14 16 14 16", "[grow,fill]", "[]6[]10[]"));
        priorityAlertCard.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:#FEF2F2");
        priorityAlertCard.setBorder(BorderFactory.createMatteBorder(0, 4, 0, 0, ThemePalette.RANK_PRIORITY_FG));

        lbPriorityTitle = new JLabel("Fokus Perbaikan Utama");
        lbPriorityTitle.setForeground(ThemePalette.RANK_PRIORITY_FG);
        lbPriorityTitle.putClientProperty(FlatClientProperties.STYLE, "font:bold 14");

        txtPriorityDetail = new JTextArea();
        txtPriorityDetail.setEditable(false);
        txtPriorityDetail.setOpaque(false);
        txtPriorityDetail.setLineWrap(true);
        txtPriorityDetail.setWrapStyleWord(true);
        txtPriorityDetail.setForeground(ThemePalette.TEXT_PRIMARY);
        txtPriorityDetail.putClientProperty(FlatClientProperties.STYLE, "font:12");

        JButton btnSeeTransparency = new JButton("Lihat Transparansi 4 Tahap SMART-SAW");
        btnSeeTransparency.putClientProperty(FlatClientProperties.STYLE,
                "background:@accentColor;foreground:rgb(255,255,255);arc:10;font:bold 12");
        btnSeeTransparency.addActionListener(e -> NavigationManager.navigateTo(ResultsPanel.class));

        priorityAlertCard.add(lbPriorityTitle);
        priorityAlertCard.add(txtPriorityDetail, "growx");
        priorityAlertCard.add(btnSeeTransparency, "right, h 32!");

        JPanel summaryTableCard = new JPanel(new MigLayout("fill, wrap, insets 12 14 12 14", "[grow,fill]", "[]8[grow,fill]"));
        summaryTableCard.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        JLabel lbSummaryHeader = new JLabel("Ringkasan Peringkat Layanan");
        lbSummaryHeader.setForeground(ThemePalette.ACCENT_NAVY);
        lbSummaryHeader.putClientProperty(FlatClientProperties.STYLE, "font:bold 14");

        summaryModel = new DefaultTableModel(new Object[]{"Rank", "Unit Layanan", "Skor Vi", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblSummary = new JTable(summaryModel);
        tblSummary.getTableHeader().setReorderingAllowed(false);
        tblSummary.putClientProperty(FlatClientProperties.STYLE, "showHorizontalLines:true;intercellSpacing:0,1");
        tblSummary.setRowHeight(34);
        TableStyleUtil.setColumnWidths(tblSummary, new int[]{0, 2, 3}, new int[]{52, 84, 175});
        TableStyleUtil.setHeaderAlignment(tblSummary, new int[]{0, 2, 3}, new int[]{JLabel.CENTER, JLabel.RIGHT, JLabel.CENTER}, JLabel.LEFT);
        tblSummary.getColumnModel().getColumn(0).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.INTEGER));
        tblSummary.getColumnModel().getColumn(2).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.DECIMAL_4));
        tblSummary.getColumnModel().getColumn(3).setCellRenderer(new StatusBadgeRenderer());

        JScrollPane tableScroll = new JScrollPane(tblSummary);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        summaryTableCard.add(lbSummaryHeader);
        summaryTableCard.add(tableScroll, "grow");

        rightCol.add(priorityAlertCard);
        rightCol.add(summaryTableCard, "grow");

        lowerSplit.add(chartCard, "grow");
        lowerSplit.add(rightCol, "grow");

        content.add(kpiRow, "growx");
        content.add(lowerSplit, "grow");

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private void loadData() {
        User currentUser = SessionContext.getCurrentUser();
        boolean isAdmin = currentUser != null && currentUser.getRole() == Role.ADMIN;
        emptyStatePanel.setActionVisible(isAdmin);

        EvaluationPeriod activePeriod = SessionContext.getActivePeriod();
        if (activePeriod == null) {
            emptyStatePanel.setMessageText(
                    "Belum Ada Periode Evaluasi",
                    "Buat periode evaluasi terlebih dahulu pada menu Input Skor & Periode untuk memulai penilaian.");
            contentLayout.show(bodyContainer, CARD_EMPTY);
            return;
        }

        Optional<SmartSawCalculationOutput> optOutput =
                ServiceRegistry.get().evaluationService().loadSavedCalculationOutput(activePeriod.getId());
        if (optOutput.isEmpty()) {
            emptyStatePanel.setMessageText(
                    "Periode " + activePeriod.getPeriodCode() + " Belum Dihitung",
                    "Isi atau impor matriks skor kepuasan untuk periode ini lalu jalankan perhitungan SMART-SAW.");
            contentLayout.show(bodyContainer, CARD_EMPTY);
            return;
        }

        SmartSawCalculationOutput output = optOutput.get();
        List<RankedAlternativeRow> ranked = output.getRankedAlternatives();
        RankedAlternativeRow top = ranked.get(0);
        RankedAlternativeRow bottom = ranked.get(ranked.size() - 1);
        double avgPref = ranked.stream().mapToDouble(RankedAlternativeRow::getPreferenceScore).average().orElse(0.0);

        kpiPeriod.setMetric(activePeriod.getPeriodCode(), activePeriod.getTitle());
        kpiTopService.setMetric(
                top.getAlternative().getCode() + " (" + NumberFormatUtil.formatDecimal4(top.getPreferenceScore()) + ")",
                top.getAlternative().getName());
        kpiPriorityService.setMetric(
                bottom.getAlternative().getCode() + " (" + NumberFormatUtil.formatDecimal4(bottom.getPreferenceScore()) + ")",
                bottom.getAlternative().getName());
        kpiAverageScore.setMetric(
                NumberFormatUtil.formatDecimal4(avgPref),
                ranked.size() + " unit layanan dievaluasi");

        chartPanel.updateData(output);

        lbPriorityTitle.setText("Prioritas Utama Perbaikan: "
                + bottom.getAlternative().getCode() + " — " + bottom.getAlternative().getName());
        txtPriorityDetail.setText(String.format(
                "Skor preferensi terendah sebesar %s (peringkat %d dari %d). "
                        + "Dimensi SERVQUAL paling lemah berada pada %s (%s) dengan skor persepsi %s (normalisasi %s). "
                        + "Disarankan menjadi fokus utama perbaikan kualitas layanan pada periode berikutnya.",
                NumberFormatUtil.formatDecimal4(bottom.getPreferenceScore()),
                bottom.getRankPosition(),
                ranked.size(),
                bottom.getWeakestCriterionCode(),
                bottom.getWeakestCriterionName(),
                NumberFormatUtil.formatScore(bottom.getWeakestCriterionScore()),
                NumberFormatUtil.formatDecimal4(bottom.getWeakestNormalizedScore())));

        summaryModel.setRowCount(0);
        for (RankedAlternativeRow row : ranked) {
            summaryModel.addRow(new Object[]{
                    row.getRankPosition(),
                    row.getAlternative().getCode() + " - " + row.getAlternative().getName(),
                    row.getPreferenceScore(),
                    row.getStatusLabel()
            });
        }

        contentLayout.show(bodyContainer, CARD_DATA);
    }
}
