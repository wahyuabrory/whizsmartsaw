package com.grandwhiz.spk.service;

import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.SawCalculationDetail;
import com.grandwhiz.spk.model.SmartSawOutput;
import java.awt.Color;
import java.awt.Font;
import java.awt.Paint;
import java.awt.image.BufferedImage;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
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
import org.jfree.chart.ui.RectangleInsets;
import org.jfree.chart.ui.TextAnchor;
import org.jfree.data.category.DefaultCategoryDataset;

/**
 * Pembentuk grafik batang JFreeChart dengan palet ketat Putih-Biru tanpa warna pelangi.
 */
public final class ChartFactoryService {

    private static final Locale ID_LOCALE = Locale.forLanguageTag("id-ID");

    private ChartFactoryService() {
    }

    public static JFreeChart createPreferenceBarChart(SmartSawOutput output) {
        return createPreferenceBarChart(output, false);
    }

    public static JFreeChart createPreferenceBarChart(SmartSawOutput output, boolean indonesianDecimal) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        List<SawCalculationDetail> ranked = output != null ? output.rankedDetails() : List.of();
        for (SawCalculationDetail row : ranked) {
            String compactName = compactUnitName(row.unitNameSnapshot());
            String label = "#" + row.rankPosition() + " " + row.unitCode() + " - " + compactName;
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
        plot.setInsets(new RectangleInsets(4.0, 4.0, 4.0, 20.0));
        plot.setRangeGridlinePaint(ThemePalette.BORDER);
        plot.setDomainGridlinesVisible(false);

        CategoryAxis domainAxis = plot.getDomainAxis();
        domainAxis.setTickLabelFont(new Font("SansSerif", Font.BOLD, 10));
        domainAxis.setTickLabelPaint(ThemePalette.TEXT_PRIMARY);
        domainAxis.setMaximumCategoryLabelLines(2);
        domainAxis.setMaximumCategoryLabelWidthRatio(0.42f);
        domainAxis.setCategoryMargin(0.24);

        DecimalFormatSymbols sym = DecimalFormatSymbols.getInstance(indonesianDecimal ? ID_LOCALE : Locale.US);
        DecimalFormat tickFmt = new DecimalFormat("0.#", sym);
        DecimalFormat itemFmt = new DecimalFormat("0.0000", sym);

        NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
        rangeAxis.setRange(0.0, 1.38);
        rangeAxis.setTickUnit(new NumberTickUnit(0.20, tickFmt));
        rangeAxis.setTickLabelFont(new Font("SansSerif", Font.PLAIN, 10));
        rangeAxis.setTickLabelPaint(ThemePalette.TEXT_SECONDARY);
        rangeAxis.setLabelFont(new Font("SansSerif", Font.BOLD, 10));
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
        renderer.setItemLabelAnchorOffset(4.0);
        renderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator("{2}", itemFmt));
        renderer.setDefaultItemLabelFont(new Font("SansSerif", Font.BOLD, 10));
        renderer.setDefaultItemLabelPaint(ThemePalette.TEXT_PRIMARY);
        plot.setRenderer(renderer);

        return chart;
    }

    public static BufferedImage createChartImage(SmartSawOutput output, int width, int height) {
        return createChartImage(output, width, height, false);
    }

    public static BufferedImage createChartImage(
            SmartSawOutput output, int width, int height, boolean indonesianDecimal) {
        JFreeChart chart = createPreferenceBarChart(output, indonesianDecimal);
        chart.setBackgroundPaint(Color.WHITE);
        return chart.createBufferedImage(width, height);
    }

    private static String compactUnitName(String unitName) {
        if (unitName == null) {
            return "";
        }
        String trimmed = unitName.trim();
        if (trimmed.toLowerCase(ID_LOCALE).startsWith("pelayanan ")) {
            return trimmed.substring("pelayanan ".length()).trim();
        }
        return trimmed;
    }
}
