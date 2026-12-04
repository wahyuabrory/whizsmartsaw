package com.grandwhiz.spk.ui.panel;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.PeriodWeight;
import com.grandwhiz.spk.model.SawCalculationDetail;
import com.grandwhiz.spk.model.SmartSawOutput;
import com.grandwhiz.spk.model.UnitCompletenessSummary;
import com.grandwhiz.spk.service.EvaluationService;
import com.grandwhiz.spk.service.ServiceRegistry;
import com.grandwhiz.spk.ui.component.AlertUtils;
import com.grandwhiz.spk.ui.component.EmptyStatePanel;
import com.grandwhiz.spk.ui.component.NumericCellRenderer;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.RoundedAccentBorder;
import com.grandwhiz.spk.ui.component.StatusBadgeRenderer;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.component.TableStyleUtil;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.grandwhiz.spk.util.SessionContext;
import com.grandwhiz.spk.util.ValidationException;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;

/**
 * Layar 6 sesuai wireframe Gambar 4.15: Transparansi 4 Tahap SMART-SAW & Finalisasi Periode (FINAL).
 */
public class CalculationPanel extends BaseForm {

    private final JLabel lbInfoStrip = new JLabel("Periode: - | Status: - | Kelengkapan: -");
    private final JButton btnRecalculate = new JButton("Hitung Ulang Penilaian");
    private final JButton btnFinalize = new JButton("Kunci Periode (Final)");

    private final DefaultTableModel weightsModel = nonEditableModel(
            new Object[]{"Kode", "Aspek Penilaian", "Tipe", "Nilai Bobot (1-100)", "Proporsi Bobot"});
    private final DefaultTableModel matrixModel = nonEditableModel(
            new Object[]{"Kode", "Unit Layanan", "Responden", "C1", "C2", "C3", "C4", "C5", "Rata-rata", "Kategori Mutu"});
    private final DefaultTableModel normModel = nonEditableModel(
            new Object[]{"Kode", "Unit Layanan", "Aspek C1", "Aspek C2", "Aspek C3", "Aspek C4", "Aspek C5"});
    private final DefaultTableModel rankModel = nonEditableModel(
            new Object[]{"Rank", "Kode", "Unit Layanan Hotel", "Rata-Rata Skor", "Kategori Mutu", "Skor Akhir", "Aspek Terlemah"});

    private final JLabel lbTopTitle = new JLabel("-");
    private final JLabel lbTopDesc = new JLabel("-");
    private final JLabel lbTopBadge = new JLabel("-");

    private final JLabel lbBottomTitle = new JLabel("-");
    private final JLabel lbBottomDesc = new JLabel("-");
    private final JLabel lbBottomBadge = new JLabel("-");

    private final JPanel bodyHolder = new JPanel(new BorderLayout());
    private final JPanel dataPanel = new JPanel(new MigLayout("wrap, fill, insets 0", "[0, grow, fill]", "[0, grow, fill]12[pref!]"));
    private EmptyStatePanel emptyState;

    public CalculationPanel() {
        setLayout(new MigLayout("wrap, fill, insets 14 16 14 16", "[0, grow, fill]", "[pref!]10[pref!]12[0, grow, fill]"));
        setBackground(ThemePalette.CANVAS);

        add(new PageHeaderPanel(
                "Hasil Penilaian & Finalisasi Periode",
                "PROCESS > Hasil Penilaian",
                "ranking.svg"), "growx");
        add(buildActionBar(), "growx");
        buildDataPanel();
        bodyHolder.setOpaque(false);
        add(bodyHolder, "grow, push");

        subscribeEvent(EventType.PERIOD_CHANGED, e -> loadData());
        subscribeEvent(EventType.CALCULATION_UPDATED, e -> loadData());
        subscribeEvent(EventType.SCORES_UPDATED, e -> loadData());
        subscribeEvent(EventType.CRITERIA_UPDATED, e -> loadData());
    }

    private JPanel buildActionBar() {
        JPanel bar = new JPanel(new MigLayout("fillx, insets 10 16 10 16", "[0, grow][pref!]8[pref!]", "[center]"));
        bar.setMinimumSize(new Dimension(0, 0));
        bar.setBackground(ThemePalette.SURFACE);
        bar.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        bar.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        lbInfoStrip.setForeground(ThemePalette.TEXT_PRIMARY);
        lbInfoStrip.putClientProperty(FlatClientProperties.STYLE, "font:bold 13");

        btnRecalculate.setIcon(SvgIconUtil.navy("process.svg", 14));
        btnRecalculate.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:8;margin:6,12,6,12");
        btnRecalculate.addActionListener(e -> runCalculation(false));

        btnFinalize.setIcon(SvgIconUtil.white("lock.svg", 14));
        btnFinalize.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:8;borderWidth:0;margin:6,14,6,14");
        btnFinalize.addActionListener(e -> confirmFinalize());

        bar.add(lbInfoStrip, "wmin 0, growx");
        bar.add(btnRecalculate);
        bar.add(btnFinalize);
        return bar;
    }

    private void buildDataPanel() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(ThemePalette.SURFACE);
        tabs.putClientProperty(FlatClientProperties.STYLE, "tabType:underlined;font:bold 12");

        JTable tblWeights = new JTable(weightsModel);
        TableStyleUtil.applyDefaultStyle(tblWeights);
        tblWeights.getColumnModel().getColumn(2).setCellRenderer(new StatusBadgeRenderer());
        tblWeights.getColumnModel().getColumn(3).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.INTEGER));
        tblWeights.getColumnModel().getColumn(4).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.DECIMAL_4));

        JTable tblMatrix = new JTable(matrixModel);
        TableStyleUtil.applyDefaultStyle(tblMatrix);
        tblMatrix.getColumnModel().getColumn(2).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.INTEGER));
        for (int c = 3; c <= 8; c++) {
            tblMatrix.getColumnModel().getColumn(c).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.SCORE_2));
        }
        tblMatrix.getColumnModel().getColumn(9).setCellRenderer(new StatusBadgeRenderer());

        JTable tblNorm = new JTable(normModel);
        TableStyleUtil.applyDefaultStyle(tblNorm);
        for (int c = 2; c <= 6; c++) {
            tblNorm.getColumnModel().getColumn(c).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.DECIMAL_4));
        }

        JTable tblRank = new JTable(rankModel);
        TableStyleUtil.applyDefaultStyle(tblRank);
        tblRank.getColumnModel().getColumn(0).setPreferredWidth(56);
        tblRank.getColumnModel().getColumn(1).setPreferredWidth(58);
        tblRank.getColumnModel().getColumn(2).setPreferredWidth(210);
        tblRank.getColumnModel().getColumn(3).setPreferredWidth(100);
        tblRank.getColumnModel().getColumn(4).setPreferredWidth(155);
        tblRank.getColumnModel().getColumn(5).setPreferredWidth(100);
        tblRank.getColumnModel().getColumn(6).setPreferredWidth(115);
        tblRank.getColumnModel().getColumn(3).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.SCORE_2));
        tblRank.getColumnModel().getColumn(4).setCellRenderer(new StatusBadgeRenderer());
        tblRank.getColumnModel().getColumn(5).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.DECIMAL_4));

        tabs.addTab("1. Proporsi Bobot", wrapTab(
                "Ringkasan bobot prioritas tiap aspek penilaian yang aktif pada periode ini.", tblWeights));
        tabs.addTab("2. Ringkasan Skor Unit", wrapTab(
                "Rata-rata skor penilaian tamu (skala 1,00-5,00) dan kategori mutu tiap unit layanan.", tblMatrix));
        tabs.addTab("3. Perbandingan Antarunit", wrapTab(
                "Perbandingan capaian tiap aspek layanan terhadap capaian tertinggi antarunit.", tblNorm));
        tabs.addTab("4. Peringkat & Skor Akhir", wrapTab(
                "Urutan peringkat unit layanan berdasarkan skor akhir tertinggi hingga prioritas perbaikan.", tblRank));
        tabs.setSelectedIndex(3);

        JPanel tabCard = new JPanel(new MigLayout("fill, insets 10 14 14 14", "[0, grow, fill]", "[0, grow, fill]"));
        tabCard.setBackground(ThemePalette.SURFACE);
        tabCard.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        tabCard.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));
        tabs.setMinimumSize(new Dimension(0, 0));
        tabCard.add(tabs, "grow, push");

        JPanel cards = new JPanel(new MigLayout("fillx, insets 0, gap 12", "[0, grow 42, fill][0, grow 58, fill]", "[fill]"));
        cards.setOpaque(false);

        JPanel topCard = createSummaryCard("Standar Mutu Tertinggi (Layanan Unggulan)", lbTopTitle, lbTopDesc, lbTopBadge, false);
        JPanel bottomCard = createSummaryCard("Rekomendasi Prioritas Utama Perbaikan", lbBottomTitle, lbBottomDesc, lbBottomBadge, true);
        cards.add(topCard, "grow");
        cards.add(bottomCard, "grow");

        dataPanel.setOpaque(false);
        dataPanel.add(tabCard, "grow, push");
        dataPanel.add(cards, "growx");

        boolean isAdmin = SessionContext.getCurrentUser() != null && SessionContext.getCurrentUser().role().isAdmin();
        emptyState = new EmptyStatePanel(
                "ranking.svg",
                "Belum Ada Hasil Penilaian",
                "Periode aktif belum pernah dihitung. Pastikan minimal 2 unit aktif dan tiap unit memiliki minimal 1 responden.",
                isAdmin ? "Jalankan Perhitungan" : null,
                isAdmin ? () -> runCalculation(false) : null);
    }

    private static JPanel wrapTab(String formulaNote, JTable table) {
        JPanel p = new JPanel(new MigLayout("wrap, fill, insets 10 0 0 0", "[0, grow, fill]", "[pref!]8[0, grow, fill]"));
        p.setMinimumSize(new Dimension(0, 0));
        p.setOpaque(false);
        JLabel note = new JLabel(formulaNote);
        note.setForeground(ThemePalette.TEXT_SECONDARY);
        note.putClientProperty(FlatClientProperties.STYLE, "font:12");
        JScrollPane sp = new JScrollPane(table);
        TableStyleUtil.styleScrollPane(sp);
        p.add(note, "wmin 0, growx");
        p.add(sp, "grow, push");
        return p;
    }

    private static JPanel createSummaryCard(String heading, JLabel t, JLabel d, JLabel b, boolean strongBorder) {
        JPanel card = new JPanel(new MigLayout("wrap, fillx, insets 14 16 14 16", "[0, grow, fill]", "[]6[]4[]10[]"));
        card.setMinimumSize(new Dimension(0, 0));
        card.setBackground(ThemePalette.SURFACE);
        card.putClientProperty(FlatClientProperties.STYLE, "arc:8;background:#FFFFFF");
        card.setBorder(strongBorder
                ? new RoundedAccentBorder()
                : BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        JLabel h = new JLabel(heading);
        h.setForeground(ThemePalette.ACCENT_NAVY);
        h.putClientProperty(FlatClientProperties.STYLE, "font:bold 14");

        t.setForeground(ThemePalette.TEXT_PRIMARY);
        t.putClientProperty(FlatClientProperties.STYLE, "font:bold 13");
        d.setForeground(ThemePalette.TEXT_SECONDARY);
        d.putClientProperty(FlatClientProperties.STYLE, "font:12");

        b.setOpaque(true);
        b.setBackground(ThemePalette.BLUE_SUBTLE_BG);
        b.setForeground(ThemePalette.ACCENT_NAVY);
        b.putClientProperty(FlatClientProperties.STYLE, "font:bold 11;arc:8");
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemePalette.BORDER_STRONG, 1, true),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));

        card.add(h, "wmin 0, growx");
        card.add(t, "wmin 0, growx");
        card.add(d, "wmin 0, growx");
        card.add(b, "wmin 0, align left");
        return card;
    }

    @Override
    public void formOpen() {
        loadData();
    }

    private void loadData() {
        EvaluationPeriod active = SessionContext.getActivePeriod();
        boolean isAdmin = SessionContext.getCurrentUser() != null && SessionContext.getCurrentUser().role().isAdmin();
        if (active == null) {
            lbInfoStrip.setText("Periode: Belum ada periode");
            btnRecalculate.setVisible(false);
            btnFinalize.setVisible(false);
            showEmpty("Pilih periode evaluasi terlebih dahulu.");
            return;
        }

        EvaluationService service = ServiceRegistry.getInstance().getEvaluationService();
        List<UnitCompletenessSummary> comp = service.getUnitCompleteness(active.id());
        long complete = comp.stream().filter(UnitCompletenessSummary::isComplete).count();
        lbInfoStrip.setText("Periode: " + active.periodCode() + " | Status: " + active.status().getCode()
                + " | Kelengkapan: " + complete + "/" + comp.size() + " unit");

        boolean canMutate = isAdmin && !active.isFinal();
        btnRecalculate.setVisible(canMutate);
        btnFinalize.setVisible(canMutate);

        Optional<SmartSawOutput> outOpt = service.loadStoredOutput(active.id());
        if (outOpt.isEmpty()) {
            showEmpty("Periode " + active.periodCode() + " belum memiliki hasil perhitungan tersimpan.");
            return;
        }

        SmartSawOutput out = outOpt.get();
        weightsModel.setRowCount(0);
        for (PeriodWeight w : out.weights()) {
            weightsModel.addRow(new Object[]{
                    w.criteriaCode(), w.criteriaName(), "Benefit", w.rawWeight(), w.normalizedWeight()
            });
        }

        matrixModel.setRowCount(0);
        normModel.setRowCount(0);
        rankModel.setRowCount(0);
        for (SawCalculationDetail d : out.rankedDetails()) {
            matrixModel.addRow(new Object[]{
                    d.unitCode(), d.unitNameSnapshot(), d.respondentCount(),
                    d.avgC1(), d.avgC2(), d.avgC3(), d.avgC4(), d.avgC5(),
                    d.overallMeanXij(), d.qualityCategory()
            });
            normModel.addRow(new Object[]{
                    d.unitCode(), d.unitNameSnapshot(),
                    d.normC1(), d.normC2(), d.normC3(), d.normC4(), d.normC5()
            });
            rankModel.addRow(new Object[]{
                    "#" + d.rankPosition(), d.unitCode(), d.unitNameSnapshot(),
                    d.overallMeanXij(), d.qualityCategory(), d.preferenceScore(), d.weakestCriteriaCode()
            });
        }

        SawCalculationDetail top = out.getTopRanked();
        SawCalculationDetail bottom = out.getBottomRanked();
        if (top != null) {
            lbTopTitle.setText("#1 " + top.unitCode() + " - " + top.unitNameSnapshot());
            lbTopDesc.setText("Skor Akhir = " + NumberFormatUtil.formatDecimal4(top.preferenceScore())
                    + " | Rata-rata = " + NumberFormatUtil.formatScore(top.overallMeanXij()));
            lbTopBadge.setText("Peringkat #1 | Kategori: " + top.qualityCategory());
        }
        if (bottom != null) {
            lbBottomTitle.setText("#" + bottom.rankPosition() + " " + bottom.unitCode() + " - " + bottom.unitNameSnapshot());
            lbBottomDesc.setText("Segera fokus perbaikan pada aspek terlemah " + bottom.weakestCriteriaCode()
                    + " (Skor Akhir = " + NumberFormatUtil.formatDecimal4(bottom.preferenceScore()) + ").");
            lbBottomBadge.setText("Aspek Terlemah: " + bottom.weakestCriteriaCode()
                    + " | Status: " + active.status().getCode());
        }

        bodyHolder.removeAll();
        bodyHolder.add(dataPanel, BorderLayout.CENTER);
        bodyHolder.revalidate();
        bodyHolder.repaint();
    }

    private void runCalculation(boolean finalizePeriod) {
        EvaluationPeriod active = SessionContext.getActivePeriod();
        if (active == null) return;
        try {
            ServiceRegistry.getInstance().getEvaluationService()
                    .executeCalculation(active.id(), finalizePeriod, null);
            if (finalizePeriod) {
                NavigationManager.refreshPeriodsAndSelect(active.id());
                AlertUtils.toastSuccess(this, "Periode " + active.periodCode() + " berhasil dikunci menjadi FINAL.");
            } else {
                AlertUtils.toastSuccess(this, "Perhitungan penilaian layanan berhasil diperbarui.");
                loadData();
            }
        } catch (ValidationException ex) {
            AlertUtils.toastError(this, ex.getMessage());
        }
    }

    private void confirmFinalize() {
        EvaluationPeriod active = SessionContext.getActivePeriod();
        if (active == null) return;
        AlertUtils.confirmDanger(
                NavigationManager.getMainFrame(),
                "Kunci Periode (Final)",
                "Setelah dikunci ke status FINAL, bobot, skor responden, dan peringkat periode "
                        + active.periodCode() + " bersifat permanen dan tidak dapat diubah lagi. Lanjutkan?",
                () -> runCalculation(true));
    }

    private void showEmpty(String msg) {
        emptyState.setMessageText("Belum Ada Hasil Penilaian", msg);
        bodyHolder.removeAll();
        bodyHolder.add(emptyState, BorderLayout.CENTER);
        bodyHolder.revalidate();
        bodyHolder.repaint();
    }

    private static DefaultTableModel nonEditableModel(Object[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}
