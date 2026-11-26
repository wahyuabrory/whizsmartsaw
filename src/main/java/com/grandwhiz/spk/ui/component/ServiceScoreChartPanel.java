package com.grandwhiz.spk.ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.SmartSawCalculationOutput;
import com.grandwhiz.spk.model.SmartSawCalculationOutput.RankedAlternativeRow;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Paint;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import javax.swing.JPanel;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.CategoryAxis;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.labels.ItemLabelAnchor;
import org.jfree.chart.labels.ItemLabelPosition;
import org.jfree.chart.labels.StandardCategoryItemLabelGenerator;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.chart.ui.TextAnchor;
import org.jfree.data.category.DefaultCategoryDataset;

/**
 * Komponen grafik batang horizontal JFreeChart untuk perbandingan skor preferensi akhir (Vi).
 */
public class ServiceScoreChartPanel extends JPanel {

    private final ChartPanel chartPanel;

    public ServiceScoreChartPanel() {
        setLayout(new BorderLayout());
        putClientProperty(FlatClientProperties.STYLE, "arc:10;background:rgb(255,255,255)");
        chartPanel = new ChartPanel(null);
        chartPanel.setOpaque(false);
        chartPanel.setBackground(Color.WHITE);
        chartPanel.setMouseWheelEnabled(false);
        chartPanel.setPopupMenu(null);
        chartPanel.setPreferredSize(new Dimension(520, 320));
        add(chartPanel, BorderLayout.CENTER);
    }

    public void updateData(SmartSawCalculationOutput output) {
        if (output == null || output.getRankedAlternatives().isEmpty()) {
            chartPanel.setChart(null);
            return;
        }
        chartPanel.setChart(createChart(output));
    }

    public static JFreeChart createChart(SmartSawCalculationOutput output) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        List<RankedAlternativeRow> ranked = output.getRankedAlternatives();
        for (RankedAlternativeRow row : ranked) {
            String categoryLabel = "#" + row.getRankPosition() + " "
                    + row.getAlternative().getCode() + " - " + row.getAlternative().getName();
            dataset.addValue(row.getPreferenceScore(), "Skor Preferensi (Vi)", categoryLabel);
        }

        JFreeChart chart = ChartFactory.createBarChart(
                "Perbandingan Skor Preferensi Layanan (SMART-SAW)",
                null,
                "Nilai Preferensi (Vi)",
                dataset,
                PlotOrientation.HORIZONTAL,
                false,
                true,
                false);

        chart.setBackgroundPaint(Color.WHITE);
        if (chart.getTitle() != null) {
            chart.getTitle().setFont(new Font("SansSerif", Font.BOLD, 14));
            chart.getTitle().setPaint(ThemePalette.ACCENT_NAVY);
        }

        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setOutlineVisible(false);
        plot.setRangeGridlinePaint(ThemePalette.BORDER);
        plot.setDomainGridlinesVisible(false);

        CategoryAxis domainAxis = plot.getDomainAxis();
        domainAxis.setTickLabelFont(new Font("SansSerif", Font.PLAIN, 11));
        domainAxis.setTickLabelPaint(ThemePalette.TEXT_PRIMARY);
        domainAxis.setMaximumCategoryLabelWidthRatio(0.45f);

        NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
        rangeAxis.setRange(0.0, 1.15);
        rangeAxis.setTickLabelFont(new Font("SansSerif", Font.PLAIN, 11));
        rangeAxis.setLabelFont(new Font("SansSerif", Font.BOLD, 11));
        rangeAxis.setLabelPaint(ThemePalette.TEXT_SECONDARY);

        int count = ranked.size();
        BarRenderer renderer = new BarRenderer() {
            @Override
            public Paint getItemPaint(int row, int column) {
                if (column == 0) {
                    return ThemePalette.RANK_EXCELLENT_FG;
                }
                if (count >= 2 && column == count - 1) {
                    return ThemePalette.RANK_PRIORITY_FG;
                }
                return ThemePalette.ACCENT_NAVY;
            }
        };
        renderer.setBarPainter(new StandardBarPainter());
        renderer.setShadowVisible(false);
        renderer.setMaximumBarWidth(0.12);

        DecimalFormat df = new DecimalFormat("0.0000", DecimalFormatSymbols.getInstance(Locale.US));
        renderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator("{2}", df));
        renderer.setDefaultItemLabelsVisible(true);
        renderer.setDefaultItemLabelFont(new Font("SansSerif", Font.BOLD, 11));
        renderer.setDefaultItemLabelPaint(ThemePalette.TEXT_PRIMARY);
        renderer.setDefaultPositiveItemLabelPosition(
                new ItemLabelPosition(ItemLabelAnchor.OUTSIDE3, TextAnchor.CENTER_LEFT));

        plot.setRenderer(renderer);
        return chart;
    }
}
