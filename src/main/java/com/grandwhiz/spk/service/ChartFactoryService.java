package com.grandwhiz.spk.service;

import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.SawCalculationDetail;
import com.grandwhiz.spk.model.SmartSawOutput;
import java.awt.Color;
import java.awt.Font;
import java.awt.Paint;
import java.awt.image.BufferedImage;
import java.util.List;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.CategoryAxis;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.axis.NumberTickUnit;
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
 * Pembentuk grafik batang JFreeChart dengan palet ketat Putih-Biru tanpa warna pelangi.
 */
public final class ChartFactoryService {

    private ChartFactoryService() {
    }

    public static JFreeChart createPreferenceBarChart(SmartSawOutput output) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        List<SawCalculationDetail> ranked = output != null ? output.rankedDetails() : List.of();
        for (SawCalculationDetail row : ranked) {
            String label = "#" + row.rankPosition() + " " + row.unitCode() + " - " + row.unitNameSnapshot();
            dataset.addValue(row.preferenceScore(), "Skor Akhir", label);
        }

        JFreeChart chart = ChartFactory.createBarChart(
                null,
                null,
                "Skor Akhir Layanan (Skala 0 - 1)",
                dataset,
                PlotOrientation.HORIZONTAL,
                false,
                true,
                false);

        chart.setBackgroundPaint(ThemePalette.SURFACE);
        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(ThemePalette.SURFACE);
        plot.setOutlineVisible(false);
        plot.setRangeGridlinePaint(ThemePalette.BORDER);
        plot.setDomainGridlinesVisible(false);

        CategoryAxis domainAxis = plot.getDomainAxis();
        domainAxis.setTickLabelFont(new Font("SansSerif", Font.BOLD, 11));
        domainAxis.setTickLabelPaint(ThemePalette.TEXT_PRIMARY);
        domainAxis.setMaximumCategoryLabelLines(2);
        domainAxis.setCategoryMargin(0.24);

        NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
        rangeAxis.setRange(0.0, 1.15);
        rangeAxis.setTickUnit(new NumberTickUnit(0.20));
        rangeAxis.setTickLabelFont(new Font("SansSerif", Font.PLAIN, 11));
        rangeAxis.setTickLabelPaint(ThemePalette.TEXT_SECONDARY);
        rangeAxis.setLabelFont(new Font("SansSerif", Font.BOLD, 11));
        rangeAxis.setLabelPaint(ThemePalette.TEXT_SECONDARY);

        int count = ranked.size();
        BarRenderer renderer = new BarRenderer() {
            @Override
            public Paint getItemPaint(int row, int column) {
                if (column == 0) {
                    return ThemePalette.ACCENT_NAVY;
                }
                if (count > 1 && column == count - 1) {
                    return ThemePalette.BLUE_PRIORITY;
                }
                return ThemePalette.BLUE_INTERACTIVE;
            }
        };
        renderer.setBarPainter(new StandardBarPainter());
        renderer.setShadowVisible(false);
        renderer.setMaximumBarWidth(0.14);
        renderer.setDefaultItemLabelsVisible(true);
        renderer.setDefaultPositiveItemLabelPosition(
                new ItemLabelPosition(ItemLabelAnchor.OUTSIDE3, TextAnchor.CENTER_LEFT));
        renderer.setItemLabelAnchorOffset(6.0);
        renderer.setDefaultItemLabelGenerator(
                new StandardCategoryItemLabelGenerator("{2}", new java.text.DecimalFormat("0.0000")));
        renderer.setDefaultItemLabelFont(new Font("SansSerif", Font.BOLD, 11));
        renderer.setDefaultItemLabelPaint(ThemePalette.TEXT_PRIMARY);
        plot.setRenderer(renderer);

        return chart;
    }

    public static BufferedImage createChartImage(SmartSawOutput output, int width, int height) {
        JFreeChart chart = createPreferenceBarChart(output);
        chart.setBackgroundPaint(Color.WHITE);
        return chart.createBufferedImage(width, height);
    }
}
