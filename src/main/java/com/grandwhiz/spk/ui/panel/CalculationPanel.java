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
import com.grandwhiz.spk.ui.component.ContextualPeriodBar;
import com.grandwhiz.spk.ui.component.EmptyStatePanel;
import com.grandwhiz.spk.ui.component.NumericCellRenderer;
import com.grandwhiz.spk.ui.component.PageHeaderPanel;
import com.grandwhiz.spk.ui.component.RoundedStyleUtil;
import com.grandwhiz.spk.ui.component.StatusBadgeRenderer;
import com.grandwhiz.spk.ui.component.SvgIconUtil;
import com.grandwhiz.spk.ui.component.TableStyleUtil;
import com.grandwhiz.spk.ui.shell.BaseForm;
import com.grandwhiz.spk.ui.shell.NavigationManager;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.SessionContext;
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
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;

/**
 * Layar 6 (Iterasi 2: EV-02, EV-04, EV-06, EV-07):
 * Transparansi 4 Tahap SMART-SAW dinamis Benefit/Cost dengan pemilih periode kontekstual,
 * kolom tabel dinamis, header tabel selaras, serta kalibrasi 1024x680.
 */
public class CalculationPanel extends BaseForm {

    private final ContextualPeriodBar periodBar = new ContextualPeriodBar("Periode Penilaian:", this::loadData);
    private final JLabel lbInfoStrip = new JLabel("Status: - | Kelengkapan: -");
    private final JButton btnRecalculate = new JButton("Hitung Ulang Penilaian");
    private final JButton btnFinalize = new JButton("Kunci Periode (Final)");

    private final DefaultTableModel weightsModel = nonEditableModel(
            new Object[]{"Kode", "Kriteria Penilaian", "Tipe Atribut", "Nilai Bobot (1-100)", "Proporsi Bobot"});
    private final DefaultTableModel matrixModel = nonEditableModel(
            new Object[]{"Kode", "Unit Layanan", "Responden", "Rata-rata"});
    private final DefaultTableModel normModel = nonEditableModel(
            new Object[]{"Kode", "Unit Layanan"});
    private final DefaultTableModel rankModel = nonEditableModel(
            new Object[]{"Rank", "Kode", "Unit Layanan Hotel", "Rata-Rata Skor", "Skor Akhir", "Kriteria Terlemah"});

    private final JTable tblWeights = new JTable(weightsModel);
    private final JTable tblMatrix = new JTable(matrixModel);
    private final JTable tblNorm = new JTable(normModel);
    private final JTable tblRank = new JTable(rankModel);

    private final JPanel bodyHolder = new JPanel(new BorderLayout());
    private final JPanel dataPanel = new JPanel(new MigLayout("fill, insets 0", "[0, grow, fill]", "[0, grow, fill]"));
    private EmptyStatePanel emptyState;

    public CalculationPanel() {
        setLayout(new MigLayout("wrap, fill, insets 12 16 12 16", "[0, grow, fill]", "[pref!]8[pref!]10[0, grow, fill]"));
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
        JPanel bar = new JPanel(new MigLayout("wrap, fillx, insets 8 14 8 14", "[0, grow, fill]", "[pref!]6[pref!]"));
        bar.setMinimumSize(new Dimension(0, 0));
        RoundedStyleUtil.styleCard(bar);

        JPanel rowTop = new JPanel(new MigLayout("fillx, insets 0", "[0, grow][pref!]8[pref!]", "[center]"));
        rowTop.setOpaque(false);

        btnRecalculate.setIcon(SvgIconUtil.navy("process.svg", 14));
        btnRecalculate.putClientProperty(FlatClientProperties.STYLE,
                "background:#FFFFFF;foreground:#01305C;borderColor:#CBD5E1;borderWidth:1;font:bold 12;arc:10;margin:6,12,6,12");
        btnRecalculate.addActionListener(e -> runCalculation(false));

        btnFinalize.setIcon(SvgIconUtil.white("lock.svg", 14));
        btnFinalize.putClientProperty(FlatClientProperties.STYLE,
                "background:#01305C;foreground:#FFFFFF;font:bold 12;arc:10;borderWidth:0;margin:6,14,6,14");
        btnFinalize.addActionListener(e -> confirmFinalize());

        rowTop.add(periodBar, "wmin 0, growx");
        rowTop.add(btnRecalculate);
        rowTop.add(btnFinalize);

        lbInfoStrip.setForeground(ThemePalette.TEXT_SECONDARY);
        lbInfoStrip.putClientProperty(FlatClientProperties.STYLE, "font:bold 11");

        bar.add(rowTop, "growx");
        bar.add(lbInfoStrip, "wmin 0, growx");
        return bar;
    }

    private void buildDataPanel() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(ThemePalette.SURFACE);
        tabs.putClientProperty(FlatClientProperties.STYLE, "tabType:underlined;font:bold 12");

        TableStyleUtil.applyDefaultStyle(tblWeights);
        tblWeights.getColumnModel().getColumn(2).setCellRenderer(new StatusBadgeRenderer());
        tblWeights.getColumnModel().getColumn(3).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.INTEGER));
        tblWeights.getColumnModel().getColumn(4).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.DECIMAL_4));
        TableStyleUtil.setColumnAlignment(tblWeights, SwingConstants.CENTER, 0);

        TableStyleUtil.applyDefaultStyle(tblMatrix);
        TableStyleUtil.applyDefaultStyle(tblNorm);

        TableStyleUtil.applyDefaultStyle(tblRank);
        tblRank.getColumnModel().getColumn(0).setPreferredWidth(56);
        tblRank.getColumnModel().getColumn(1).setPreferredWidth(60);
        tblRank.getColumnModel().getColumn(2).setPreferredWidth(250);
        tblRank.getColumnModel().getColumn(3).setPreferredWidth(110);
        tblRank.getColumnModel().getColumn(4).setPreferredWidth(110);
        tblRank.getColumnModel().getColumn(5).setPreferredWidth(118);
        tblRank.getColumnModel().getColumn(3).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.SCORE_2));
        tblRank.getColumnModel().getColumn(4).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.DECIMAL_4));
        TableStyleUtil.setColumnAlignment(tblRank, SwingConstants.CENTER, 0, 1, 5);

        tabs.addTab("1. Proporsi Bobot", wrapTab(
                "Ringkasan bobot prioritas dan sifat atribut (Benefit/Cost) kriteria aktif pada periode ini.", tblWeights));
        tabs.addTab("2. Ringkasan Skor Unit", wrapTab(
                "Rata-rata skor penilaian tamu (skala 1,00-5,00) tiap unit layanan berdasarkan kriteria aktif.", tblMatrix));
        tabs.addTab("3. Perbandingan Antarunit", wrapTab(
                "Hasil perbandingan ternormalisasi antarunit pada skala 0 sampai 1 sesuai sifat kriteria (Benefit maupun Cost).", tblNorm));
        tabs.addTab("4. Peringkat & Skor Akhir", wrapTab(
                "Urutan peringkat unit layanan berdasarkan skor akhir tertinggi hingga prioritas perbaikan.", tblRank));
        tabs.setSelectedIndex(3);

        JPanel tabCard = new JPanel(new MigLayout("fill, insets 10 12 12 12", "[0, grow, fill]", "[0, grow, fill]"));
        RoundedStyleUtil.styleCard(tabCard);
        tabs.setMinimumSize(new Dimension(0, 0));
        tabCard.add(tabs, "grow, push");

        dataPanel.setOpaque(false);
        dataPanel.add(tabCard, "grow, push");

        boolean isAdmin = SessionContext.getCurrentUser() != null && SessionContext.getCurrentUser().role().isAdmin();
        emptyState = new EmptyStatePanel(
                "ranking.svg",
                "Belum Ada Hasil Penilaian",
                "Periode aktif belum pernah dihitung. Pastikan minimal 2 unit aktif, minimal 2 kriteria aktif, dan tiap unit memiliki minimal 1 responden.",
                isAdmin ? "Jalankan Perhitungan" : null,
                isAdmin ? () -> runCalculation(false) : null);
    }

    private static JPanel wrapTab(String formulaNote, JTable table) {
        JPanel p = new JPanel(new MigLayout("wrap, fill, insets 8 0 0 0", "[0, grow, fill]", "[pref!]6[0, grow, fill]"));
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

    @Override
    public void formOpen() {
        loadData();
    }

    private void loadData() {
        EvaluationPeriod active = periodBar.reloadAndSyncSelection();
        boolean isAdmin = SessionContext.getCurrentUser() != null && SessionContext.getCurrentUser().role().isAdmin();
        if (active == null) {
            lbInfoStrip.setText("Status: Belum ada periode");
            btnRecalculate.setVisible(false);
            btnFinalize.setVisible(false);
            showEmpty("Pilih periode evaluasi terlebih dahulu.");
            return;
        }

        EvaluationService service = ServiceRegistry.getInstance().getEvaluationService();
        List<UnitCompletenessSummary> comp = service.getUnitCompleteness(active.id());
        long complete = comp.stream().filter(UnitCompletenessSummary::isComplete).count();
        lbInfoStrip.setText("Status: " + active.status().getCode()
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
        List<PeriodWeight> weights = out.weights();
        int m = weights.size();

        weightsModel.setRowCount(0);
        for (PeriodWeight w : weights) {
            weightsModel.addRow(new Object[]{
                    w.criteriaCode(), w.criteriaName(), w.getAttributeLabel(), w.rawWeight(), w.normalizedWeight()
            });
        }

        rebuildDynamicColumns(weights);

        matrixModel.setRowCount(0);
        normModel.setRowCount(0);
        rankModel.setRowCount(0);
        for (SawCalculationDetail d : out.rankedDetails()) {
            double[] avgs = d.averagesArray();
            Object[] mRow = new Object[4 + m];
            mRow[0] = d.unitCode();
            mRow[1] = d.unitNameSnapshot();
            mRow[2] = d.respondentCount();
            for (int j = 0; j < m; j++) {
                mRow[3 + j] = j < avgs.length ? avgs[j] : 0.0;
            }
            mRow[3 + m] = d.overallMeanXij();
            matrixModel.addRow(mRow);

            double[] norms = d.normalizedArray();
            Object[] nRow = new Object[2 + m];
            nRow[0] = d.unitCode();
            nRow[1] = d.unitNameSnapshot();
            for (int j = 0; j < m; j++) {
                nRow[2 + j] = j < norms.length ? norms[j] : 0.0;
            }
            normModel.addRow(nRow);

            rankModel.addRow(new Object[]{
                    "#" + d.rankPosition(), d.unitCode(), d.unitNameSnapshot(),
                    d.overallMeanXij(), d.preferenceScore(), d.weakestCriteriaCode()
            });
        }

        bodyHolder.removeAll();
        bodyHolder.add(dataPanel, BorderLayout.CENTER);
        bodyHolder.revalidate();
        bodyHolder.repaint();
    }

    private void rebuildDynamicColumns(List<PeriodWeight> weights) {
        int m = weights.size();

        Object[] matCols = new Object[4 + m];
        matCols[0] = "Kode";
        matCols[1] = "Unit Layanan";
        matCols[2] = "Responden";
        for (int j = 0; j < m; j++) {
            matCols[3 + j] = weights.get(j).criteriaCode();
        }
        matCols[3 + m] = "Rata-rata";
        matrixModel.setColumnIdentifiers(matCols);
        tblMatrix.getColumnModel().getColumn(0).setPreferredWidth(54);
        tblMatrix.getColumnModel().getColumn(1).setPreferredWidth(210);
        tblMatrix.getColumnModel().getColumn(2).setPreferredWidth(85);
        tblMatrix.getColumnModel().getColumn(2).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.INTEGER));
        for (int j = 0; j < m; j++) {
            tblMatrix.getColumnModel().getColumn(3 + j).setPreferredWidth(66);
            tblMatrix.getColumnModel().getColumn(3 + j).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.SCORE_2));
        }
        tblMatrix.getColumnModel().getColumn(3 + m).setPreferredWidth(82);
        tblMatrix.getColumnModel().getColumn(3 + m).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.SCORE_2));
        TableStyleUtil.setColumnAlignment(tblMatrix, SwingConstants.CENTER, 0);

        Object[] normCols = new Object[2 + m];
        normCols[0] = "Kode";
        normCols[1] = "Unit Layanan";
        for (int j = 0; j < m; j++) {
            PeriodWeight w = weights.get(j);
            normCols[2 + j] = w.criteriaCode() + (w.isCost() ? " (Cost)" : "");
        }
        normModel.setColumnIdentifiers(normCols);
        tblNorm.getColumnModel().getColumn(0).setPreferredWidth(54);
        tblNorm.getColumnModel().getColumn(1).setPreferredWidth(210);
        for (int j = 0; j < m; j++) {
            tblNorm.getColumnModel().getColumn(2 + j).setPreferredWidth(92);
            tblNorm.getColumnModel().getColumn(2 + j).setCellRenderer(new NumericCellRenderer(NumericCellRenderer.Mode.DECIMAL_4));
        }
        TableStyleUtil.setColumnAlignment(tblNorm, SwingConstants.CENTER, 0);
    }

    private void runCalculation(boolean finalizePeriod) {
        EvaluationPeriod active = periodBar.getSelectedPeriod();
        if (active == null) return;
        btnRecalculate.setEnabled(false);
        btnFinalize.setEnabled(false);
        setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.WAIT_CURSOR));

        new javax.swing.SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                ServiceRegistry.getInstance().getEvaluationService()
                        .executeCalculation(active.id(), finalizePeriod, null);
                return null;
            }

            @Override
            protected void done() {
                setCursor(java.awt.Cursor.getDefaultCursor());
                btnRecalculate.setEnabled(true);
                btnFinalize.setEnabled(true);
                try {
                    get();
                    if (finalizePeriod) {
                        NavigationManager.refreshPeriodsAndSelect(active.id());
                        AlertUtils.toastSuccess(CalculationPanel.this,
                                "Periode " + active.periodCode() + " berhasil dikunci menjadi FINAL.");
                    } else {
                        AlertUtils.toastSuccess(CalculationPanel.this,
                                "Perhitungan penilaian layanan berhasil diperbarui.");
                        loadData();
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    AlertUtils.toastError(CalculationPanel.this, cause.getMessage());
                }
            }
        }.execute();
    }

    private void confirmFinalize() {
        EvaluationPeriod active = periodBar.getSelectedPeriod();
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
}
