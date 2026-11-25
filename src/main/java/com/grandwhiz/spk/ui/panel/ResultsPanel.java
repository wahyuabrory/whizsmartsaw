package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.Criterion;
import com.grandwhiz.spk.model.CriterionType;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.Role;
import com.grandwhiz.spk.model.ServiceAlternative;
import com.grandwhiz.spk.model.SmartSawCalculationOutput;
import com.grandwhiz.spk.model.SmartSawCalculationOutput.CriterionWeightRow;
import com.grandwhiz.spk.model.SmartSawCalculationOutput.RankedAlternativeRow;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.EmptyStatePanel;
import com.grandwhiz.spk.ui.component.MessageModal;
import com.grandwhiz.spk.ui.component.ModalBorder;
import com.grandwhiz.spk.ui.component.NumericCellRenderer;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.StatusBadgeRenderer;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.component.TableStyleUtil;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.AppException;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.grandwhiz.spk.util.SessionContext;
import java.awt.CardLayout;
import java.awt.Color;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;
import raven.modal.ModalDialog;
import raven.modal.Toast;
import raven.modal.option.Option;

/**
 * Halaman transparansi 4 tahap perhitungan SMART-SAW, peringkat, dan rekomendasi prioritas perbaikan (F6, FR-07, FR-08).
 */
public class ResultsPanel extends BaseForm {

    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    private static final String CARD_TABS = "TABS";
    private static final String CARD_EMPTY = "EMPTY";

    private JLabel lbPeriodInfo;
    private JButton btnRecalculate;

    private CardLayout contentLayout;
    private JPanel bodyContainer;
    private EmptyStatePanel emptyStatePanel;

    private DefaultTableModel weightsModel;
    private JLabel lbWeightTotal;

    private JTable tblMatrixX;
    private JTable tblMatrixR;
    private DefaultTableModel rankingModel;

    private JLabel lbBestSummary;
    private JTextArea txtPriorityRecommendation;

    public ResultsPanel() {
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
        setLayout(new MigLayout("fillx, wrap, insets 14 18 18 18", "[fill]", "[]12[]12[grow,fill]"));

        add(new PageHeaderPanel("result.svg", "Hasil Perhitungan SMART-SAW & Peringkat", "PROCESS > Hasil SMART-SAW"));

        JPanel actionCard = new JPanel(new MigLayout("insets 10 14 10 14, gapx 8", "[]push[][]", "[]"));
        actionCard.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");

        lbPeriodInfo = new JLabel("Periode: -");
        lbPeriodInfo.setForeground(ThemePalette.ACCENT_NAVY);
        lbPeriodInfo.putClientProperty(FlatClientProperties.STYLE, "font:bold 13");

        btnRecalculate = new JButton("Hitung Ulang SMART-SAW", SvgIconUtil.icon("process.svg", 0.45f));
        btnRecalculate.putClientProperty(FlatClientProperties.STYLE, "background:@accentColor;foreground:rgb(255,255,255);font:bold 12");
        btnRecalculate.addActionListener(e -> confirmRecalculate());

        JButton btnExportPdf = new JButton("Ekspor Laporan PDF", SvgIconUtil.icon("pdf.svg", 0.45f));
        btnExportPdf.addActionListener(e -> NavigationManager.navigateTo(ReportPanel.class));

        actionCard.add(lbPeriodInfo);
        actionCard.add(btnRecalculate, "h 34!");
        actionCard.add(btnExportPdf, "h 34!");

        contentLayout = new CardLayout();
        bodyContainer = new JPanel(contentLayout);
        bodyContainer.setOpaque(false);

        emptyStatePanel = new EmptyStatePanel(
                "result.svg",
                "Belum Ada Hasil Perhitungan",
                "Periode yang dipilih belum dihitung dengan metode SMART dan SAW.",
                "Input Skor & Hitung",
                () -> NavigationManager.navigateTo(InputScoresPanel.class));

        JTabbedPane tabs = new JTabbedPane();
        tabs.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_TYPE, FlatClientProperties.TABBED_PANE_TAB_TYPE_UNDERLINED);
        tabs.addTab("1. Bobot SMART", createWeightsTab());
        tabs.addTab("2. Matriks Keputusan (X)", createDecisionMatrixTab());
        tabs.addTab("3. Normalisasi SAW (R)", createNormalizedMatrixTab());
        tabs.addTab("4. Preferensi & Peringkat (V)", createRankingTab());

        JPanel tabsCard = new JPanel(new MigLayout("fill, insets 10 14 14 14", "[grow,fill]", "[grow,fill]"));
        tabsCard.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");
        tabsCard.add(tabs, "grow");

        bodyContainer.add(tabsCard, CARD_TABS);
        bodyContainer.add(emptyStatePanel, CARD_EMPTY);

        add(actionCard);
        add(bodyContainer, "grow");
    }

    private JPanel createWeightsTab() {
        JPanel panel = new JPanel(new MigLayout("fill, wrap, insets 12 4 4 4", "[grow,fill]", "[]8[grow,fill][]"));
        panel.setOpaque(false);

        JLabel formula = new JLabel("Rumus Pembobotan SMART: Wj = wj / Σwj  (memastikan ΣWj = 1.0000)");
        formula.setForeground(ThemePalette.TEXT_SECONDARY);
        formula.putClientProperty(FlatClientProperties.STYLE, "font:12");

        weightsModel = new DefaultTableModel(
                new Object[]{"Kode", "Dimensi SERVQUAL", "Tipe", "Bobot Mentah (wj)", "Bobot SMART (Wj)"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblWeights = new JTable(weightsModel);
        styleTable(tblWeights);
        TableStyleUtil.setColumnWidths(tblWeights, new int[]{0, 2, 3, 4}, new int[]{70, 110, 150, 160});
        TableStyleUtil.setHeaderAlignment(tblWeights,
                new int[]{0, 2, 3, 4},
                new int[]{JLabel.CENTER, JLabel.CENTER, JLabel.RIGHT, JLabel.RIGHT},
                JLabel.LEFT);
        tblWeights.getColumnModel().getColumn(2).setCellRenderer(new StatusBadgeRenderer());
        tblWeights.getColumnModel().getColumn(3).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.SCORE_2));
        tblWeights.getColumnModel().getColumn(4).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.DECIMAL_4));

        lbWeightTotal = new JLabel("Total Σwj = - | Total ΣWj = -");
        lbWeightTotal.setForeground(ThemePalette.ACCENT_NAVY);
        lbWeightTotal.putClientProperty(FlatClientProperties.STYLE, "font:bold 13");

        JScrollPane scroll = new JScrollPane(tblWeights);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        panel.add(formula);
        panel.add(scroll, "grow");
        panel.add(lbWeightTotal, "right");
        return panel;
    }

    private JPanel createDecisionMatrixTab() {
        JPanel panel = new JPanel(new MigLayout("fill, wrap, insets 12 4 4 4", "[grow,fill]", "[]8[grow,fill]"));
        panel.setOpaque(false);

        JLabel info = new JLabel("Matriks Keputusan (X): Skor indeks kepuasan persepsi kinerja pelanggan (skala 1.00 - 5.00).");
        info.setForeground(ThemePalette.TEXT_SECONDARY);
        info.putClientProperty(FlatClientProperties.STYLE, "font:12");

        tblMatrixX = new JTable();
        styleTable(tblMatrixX);
        JScrollPane scroll = new JScrollPane(tblMatrixX);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        panel.add(info);
        panel.add(scroll, "grow");
        return panel;
    }

    private JPanel createNormalizedMatrixTab() {
        JPanel panel = new JPanel(new MigLayout("fill, wrap, insets 12 4 4 4", "[grow,fill]", "[]8[grow,fill]"));
        panel.setOpaque(false);

        JLabel info = new JLabel("Rumus Normalisasi SAW: Rij = Xij / Max(Xj) untuk BENEFIT  |  Rij = Min(Xj) / Xij untuk COST.");
        info.setForeground(ThemePalette.TEXT_SECONDARY);
        info.putClientProperty(FlatClientProperties.STYLE, "font:12");

        tblMatrixR = new JTable();
        styleTable(tblMatrixR);
        JScrollPane scroll = new JScrollPane(tblMatrixR);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        panel.add(info);
        panel.add(scroll, "grow");
        return panel;
    }

    private JPanel createRankingTab() {
        JPanel panel = new JPanel(new MigLayout("fill, wrap, insets 12 4 4 4", "[grow,fill]", "[]8[grow,fill][]"));
        panel.setOpaque(false);

        JLabel info = new JLabel("Skor Preferensi Akhir SAW: Vi = Σ(Wj × Rij), diurutkan dari skor tertinggi (Rank 1) hingga terendah.");
        info.setForeground(ThemePalette.TEXT_SECONDARY);
        info.putClientProperty(FlatClientProperties.STYLE, "font:12");

        rankingModel = new DefaultTableModel(
                new Object[]{"Rank", "Kode", "Unit Layanan Hotel", "Skor Akhir (Vi)", "Status Evaluasi", "Dimensi SERVQUAL Terlemah"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblRank = new JTable(rankingModel);
        styleTable(tblRank);
        TableStyleUtil.setColumnWidths(tblRank, new int[]{0, 1, 3, 4}, new int[]{55, 65, 115, 185});
        TableStyleUtil.setHeaderAlignment(tblRank,
                new int[]{0, 1, 3, 4},
                new int[]{JLabel.CENTER, JLabel.CENTER, JLabel.RIGHT, JLabel.CENTER},
                JLabel.LEFT);
        tblRank.getColumnModel().getColumn(0).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.INTEGER));
        tblRank.getColumnModel().getColumn(3).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.DECIMAL_4));
        tblRank.getColumnModel().getColumn(4).setCellRenderer(new StatusBadgeRenderer());

        JScrollPane scroll = new JScrollPane(tblRank);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        JPanel recommendationGrid = new JPanel(new MigLayout("insets 0, gapx 12", "[42%,grow,fill][58%,grow,fill]", "[fill]"));
        recommendationGrid.setOpaque(false);

        JPanel bestBox = new JPanel(new MigLayout("fillx, wrap, insets 12 14 12 14", "[grow,fill]", "[]4[]"));
        bestBox.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:#F0FDF4");
        bestBox.setBorder(BorderFactory.createMatteBorder(0, 4, 0, 0, ThemePalette.RANK_EXCELLENT_FG));
        JLabel lbBestHead = new JLabel("Standar Mutu Tertinggi (Layanan Unggulan)");
        lbBestHead.setForeground(ThemePalette.RANK_EXCELLENT_FG);
        lbBestHead.putClientProperty(FlatClientProperties.STYLE, "font:bold 13");
        lbBestSummary = new JLabel("-");
        lbBestSummary.setForeground(ThemePalette.TEXT_PRIMARY);
        lbBestSummary.putClientProperty(FlatClientProperties.STYLE, "font:12");
        bestBox.add(lbBestHead);
        bestBox.add(lbBestSummary);

        JPanel priorityBox = new JPanel(new MigLayout("fillx, wrap, insets 12 14 12 14", "[grow,fill]", "[]4[]"));
        priorityBox.putClientProperty(FlatClientProperties.STYLE, "arc:10;background:#FEF2F2");
        priorityBox.setBorder(BorderFactory.createMatteBorder(0, 4, 0, 0, ThemePalette.RANK_PRIORITY_FG));
        JLabel lbPriorityHead = new JLabel("Rekomendasi Prioritas Utama Perbaikan");
        lbPriorityHead.setForeground(ThemePalette.RANK_PRIORITY_FG);
        lbPriorityHead.putClientProperty(FlatClientProperties.STYLE, "font:bold 13");
        txtPriorityRecommendation = new JTextArea();
        txtPriorityRecommendation.setEditable(false);
        txtPriorityRecommendation.setOpaque(false);
        txtPriorityRecommendation.setLineWrap(true);
        txtPriorityRecommendation.setWrapStyleWord(true);
        txtPriorityRecommendation.setForeground(ThemePalette.TEXT_PRIMARY);
        txtPriorityRecommendation.putClientProperty(FlatClientProperties.STYLE, "font:12");
        priorityBox.add(lbPriorityHead);
        priorityBox.add(txtPriorityRecommendation, "growx");

        recommendationGrid.add(bestBox, "grow");
        recommendationGrid.add(priorityBox, "grow");

        panel.add(info);
        panel.add(scroll, "grow");
        panel.add(recommendationGrid, "growx");
        return panel;
    }

    private void loadData() {
        User currentUser = SessionContext.getCurrentUser();
        boolean isAdmin = currentUser != null && currentUser.getRole() == Role.ADMIN;
        btnRecalculate.setVisible(isAdmin);
        emptyStatePanel.setActionVisible(isAdmin);

        EvaluationPeriod activePeriod = SessionContext.getActivePeriod();
        if (activePeriod == null) {
            lbPeriodInfo.setText("Belum ada periode evaluasi");
            btnRecalculate.setEnabled(false);
            contentLayout.show(bodyContainer, CARD_EMPTY);
            return;
        }

        String ts = activePeriod.getCalculatedAt() != null
                ? "  |  Dihitung: " + TS_FORMAT.format(activePeriod.getCalculatedAt())
                : "  |  Belum dihitung";
        lbPeriodInfo.setText("Periode: " + activePeriod.getDisplayLabel() + ts);
        btnRecalculate.setEnabled(isAdmin);

        Optional<SmartSawCalculationOutput> optOutput =
                ServiceRegistry.get().evaluationService().loadSavedCalculationOutput(activePeriod.getId());
        if (optOutput.isEmpty()) {
            emptyStatePanel.setMessageText(
                    "Periode " + activePeriod.getPeriodCode() + " Belum Memiliki Hasil",
                    "Silakan lengkapi matriks skor kepuasan terlebih dahulu lalu jalankan perhitungan SMART & SAW.");
            contentLayout.show(bodyContainer, CARD_EMPTY);
            return;
        }

        SmartSawCalculationOutput output = optOutput.get();
        populateWeightsTab(output);
        populateDecisionMatrixTab(output);
        populateNormalizedMatrixTab(output);
        populateRankingTab(output);
        contentLayout.show(bodyContainer, CARD_TABS);
    }

    private void populateWeightsTab(SmartSawCalculationOutput output) {
        weightsModel.setRowCount(0);
        double totalRaw = 0.0;
        double totalNorm = 0.0;
        for (CriterionWeightRow w : output.getSmartWeights()) {
            Criterion c = w.getCriterion();
            totalRaw += w.getRawWeight();
            totalNorm += w.getNormalizedWeight();
            weightsModel.addRow(new Object[]{
                    c.getCode(),
                    c.getName(),
                    c.getType().getCode(),
                    w.getRawWeight(),
                    w.getNormalizedWeight()
            });
        }
        lbWeightTotal.setText(String.format(
                "Total Bobot Mentah (Σwj) = %s  |  Total Bobot Ternormalisasi SMART (ΣWj) = %s",
                NumberFormatUtil.formatScore(totalRaw),
                NumberFormatUtil.formatDecimal4(totalNorm)));
    }

    private void populateDecisionMatrixTab(SmartSawCalculationOutput output) {
        List<CriterionWeightRow> weights = output.getSmartWeights();
        List<ServiceAlternative> alts = output.getAlternatives();
        double[][] matrix = output.getDecisionMatrix();
        int[][] counts = output.getRespondentCounts();

        List<String> cols = new ArrayList<>();
        cols.add("Kode");
        cols.add("Unit Layanan");
        for (CriterionWeightRow w : weights) {
            cols.add(w.getCriterion().getCode());
        }
        cols.add("Rata-rata");
        cols.add("Responden");

        DefaultTableModel model = new DefaultTableModel(cols.toArray(), 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (int i = 0; i < alts.size(); i++) {
            Object[] row = new Object[cols.size()];
            row[0] = alts.get(i).getCode();
            row[1] = alts.get(i).getName();
            double sum = 0.0;
            int maxResp = 0;
            for (int j = 0; j < weights.size(); j++) {
                row[2 + j] = matrix[i][j];
                sum += matrix[i][j];
                if (counts[i][j] > maxResp) {
                    maxResp = counts[i][j];
                }
            }
            row[2 + weights.size()] = sum / weights.size();
            row[3 + weights.size()] = maxResp;
            model.addRow(row);
        }

        tblMatrixX.setModel(model);
        tblMatrixX.getColumnModel().getColumn(0).setMaxWidth(65);
        tblMatrixX.getColumnModel().getColumn(1).setPreferredWidth(230);
        NumericCellRenderer scoreRenderer = new NumericCellRenderer(NumericCellRenderer.Mode.SCORE_2);
        for (int j = 0; j <= weights.size(); j++) {
            tblMatrixX.getColumnModel().getColumn(2 + j).setCellRenderer(scoreRenderer);
        }
        tblMatrixX.getColumnModel().getColumn(cols.size() - 1)
                .setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.INTEGER));
    }

    private void populateNormalizedMatrixTab(SmartSawCalculationOutput output) {
        List<CriterionWeightRow> weights = output.getSmartWeights();
        List<ServiceAlternative> alts = output.getAlternatives();
        double[][] normMatrix = output.getNormalizedMatrix();
        double[] extremes = output.getColumnExtremes();

        List<String> cols = new ArrayList<>();
        cols.add("Kode");
        cols.add("Unit Layanan");
        for (CriterionWeightRow w : weights) {
            Criterion c = w.getCriterion();
            cols.add(c.getCode() + " (" + c.getType().getCode() + ")");
        }

        DefaultTableModel model = new DefaultTableModel(cols.toArray(), 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (int i = 0; i < alts.size(); i++) {
            Object[] row = new Object[cols.size()];
            row[0] = alts.get(i).getCode();
            row[1] = alts.get(i).getName();
            for (int j = 0; j < weights.size(); j++) {
                row[2 + j] = normMatrix[i][j];
            }
            model.addRow(row);
        }

        Object[] extremeRow = new Object[cols.size()];
        extremeRow[0] = "REF";
        extremeRow[1] = "Acuan Max (Benefit) / Min (Cost)";
        for (int j = 0; j < weights.size(); j++) {
            CriterionType type = weights.get(j).getCriterion().getType();
            extremeRow[2 + j] = (type == CriterionType.BENEFIT ? "Max " : "Min ") + NumberFormatUtil.formatScore(extremes[j]);
        }
        model.addRow(extremeRow);

        tblMatrixR.setModel(model);
        tblMatrixR.getColumnModel().getColumn(0).setMaxWidth(65);
        tblMatrixR.getColumnModel().getColumn(1).setPreferredWidth(230);
        NumericCellRenderer dec4 = new NumericCellRenderer(NumericCellRenderer.Mode.DECIMAL_4);
        for (int j = 0; j < weights.size(); j++) {
            tblMatrixR.getColumnModel().getColumn(2 + j).setCellRenderer(dec4);
        }
    }

    private void populateRankingTab(SmartSawCalculationOutput output) {
        rankingModel.setRowCount(0);
        List<RankedAlternativeRow> ranked = output.getRankedAlternatives();
        for (RankedAlternativeRow r : ranked) {
            String weakest = String.format(
                    "%s — %s (X=%s, R=%s)",
                    r.getWeakestCriterionCode(),
                    r.getWeakestCriterionName(),
                    NumberFormatUtil.formatScore(r.getWeakestCriterionScore()),
                    NumberFormatUtil.formatDecimal4(r.getWeakestNormalizedScore()));
            rankingModel.addRow(new Object[]{
                    r.getRankPosition(),
                    r.getAlternative().getCode(),
                    r.getAlternative().getName(),
                    r.getPreferenceScore(),
                    r.getStatusLabel(),
                    weakest
            });
        }

        RankedAlternativeRow top = ranked.get(0);
        RankedAlternativeRow bottom = ranked.get(ranked.size() - 1);

        lbBestSummary.setText(String.format(
                "<html><b>%s — %s</b><br/>Skor Preferensi Akhir (Vi): <b>%s</b> (Peringkat #1 dari %d layanan).</html>",
                top.getAlternative().getCode(),
                top.getAlternative().getName(),
                NumberFormatUtil.formatDecimal4(top.getPreferenceScore()),
                ranked.size()));

        txtPriorityRecommendation.setText(String.format(
                "%s — %s memperoleh skor preferensi terendah (%s, Peringkat #%d). "
                        + "Dimensi SERVQUAL paling lemah adalah %s (%s) dengan skor persepsi %s (normalisasi %s). "
                        + "Manajemen disarankan memprioritaskan evaluasi dan perbaikan pada dimensi tersebut.",
                bottom.getAlternative().getCode(),
                bottom.getAlternative().getName(),
                NumberFormatUtil.formatDecimal4(bottom.getPreferenceScore()),
                bottom.getRankPosition(),
                bottom.getWeakestCriterionCode(),
                bottom.getWeakestCriterionName(),
                NumberFormatUtil.formatScore(bottom.getWeakestCriterionScore()),
                NumberFormatUtil.formatDecimal4(bottom.getWeakestNormalizedScore())));
    }

    private void confirmRecalculate() {
        EvaluationPeriod activePeriod = SessionContext.getActivePeriod();
        if (activePeriod == null) {
            return;
        }
        Option option = ModalDialog.createOption();
        option.setBackground(Color.BLACK);
        ModalDialog.showModal(
                NavigationManager.getMainFrame(),
                new MessageModal(
                        MessageModal.Type.INFO,
                        "Jalankan perhitungan ulang SMART-SAW untuk periode " + activePeriod.getPeriodCode()
                                + " menggunakan bobot kriteria aktif dan data skor tersimpan saat ini?",
                        "Konfirmasi Hitung Ulang",
                        ModalBorder.YES_NO_OPTION,
                        (controller, action) -> {
                            if (action == ModalBorder.YES_OPTION) {
                                try {
                                    ServiceRegistry.get().evaluationService().calculateAndSave(activePeriod.getId());
                                    loadData();
                                    Toast.show(ResultsPanel.this, Toast.Type.SUCCESS,
                                            "Perhitungan ulang SMART-SAW selesai.", AlertUtils.getOptionAlert());
                                } catch (AppException ex) {
                                    Toast.show(ResultsPanel.this, Toast.Type.WARNING,
                                            ex.getMessage(), AlertUtils.getOptionAlert());
                                }
                            }
                        }),
                option);
    }

    private void styleTable(JTable table) {
        table.getTableHeader().setReorderingAllowed(false);
        table.setRowHeight(36);
        table.putClientProperty(FlatClientProperties.STYLE, "showHorizontalLines:true;intercellSpacing:0,1");
    }
}
