package com.grandwhiz.spk.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grandwhiz.spk.config.ThemePalette;
import com.grandwhiz.spk.model.PeriodWeight;
import com.grandwhiz.spk.model.SawCalculationRun;
import com.grandwhiz.spk.model.ServqualCriterion;
import com.grandwhiz.spk.model.SmartSawOutput;
import com.grandwhiz.spk.model.UnitRawAggregate;
import com.grandwhiz.spk.service.SmartSawCalculator;
import com.grandwhiz.spk.ui.component.ServiceScoreChartPanel;
import com.grandwhiz.spk.ui.component.StatusBadgeRenderer;
import java.awt.Color;
import java.awt.Component;
import java.time.Instant;
import java.util.List;
import javax.swing.JTable;
import org.jfree.chart.JFreeChart;
import org.junit.jupiter.api.Test;

class UiComponentsSmokeTest {

    @Test
    void chartPanelGeneratesSortedWhiteBlueHorizontalBarChart() {
        List<ServqualCriterion> criteria = List.of(
                new ServqualCriterion(1, "C1", "Tangibles", "BENEFIT", ""),
                new ServqualCriterion(2, "C2", "Reliability", "BENEFIT", ""),
                new ServqualCriterion(3, "C3", "Responsiveness", "BENEFIT", ""),
                new ServqualCriterion(4, "C4", "Assurance", "BENEFIT", ""),
                new ServqualCriterion(5, "C5", "Empathy", "BENEFIT", ""));

        List<UnitRawAggregate> units = List.of(
                new UnitRawAggregate(1, "A1", "Front Office", 50, 4.22, 4.20, 4.18, 4.36, 4.40),
                new UnitRawAggregate(2, "A2", "Housekeeping", 50, 3.66, 3.78, 3.80, 4.02, 3.80),
                new UnitRawAggregate(3, "A3", "Restoran", 50, 4.10, 4.36, 3.92, 4.24, 4.20),
                new UnitRawAggregate(4, "A4", "Room Service", 50, 3.42, 3.34, 3.02, 3.50, 3.50),
                new UnitRawAggregate(5, "A5", "Rekreasi", 50, 3.56, 3.60, 3.80, 3.96, 3.84),
                new UnitRawAggregate(6, "A6", "Banquet", 50, 3.82, 4.18, 3.90, 4.28, 4.26));

        SmartSawCalculator calc = new SmartSawCalculator();
        List<PeriodWeight> weights = calc.normalizeWeights(1L, criteria, new int[]{80, 95, 85, 75, 65});
        SmartSawOutput out = calc.calculate(units, weights,
                new SawCalculationRun(1L, 1L, 1L, "Admin", Instant.now(), true, "Test"));

        JFreeChart chart = ServiceScoreChartPanel.createChart(out);
        assertNotNull(chart);
        assertEquals(6, chart.getCategoryPlot().getDataset().getColumnCount());
        assertEquals("#1 A1 - Front Office", chart.getCategoryPlot().getDataset().getColumnKey(0));
        assertEquals("#6 A4 - Room Service", chart.getCategoryPlot().getDataset().getColumnKey(5));

        Color barTop = (Color) chart.getCategoryPlot().getRenderer().getItemPaint(0, 0);
        Color barBottom = (Color) chart.getCategoryPlot().getRenderer().getItemPaint(0, 5);
        assertEquals(ThemePalette.ACCENT_NAVY, barTop);
        assertEquals(ThemePalette.BLUE_PRIORITY, barBottom);
        assertTrue(barTop.getBlue() >= barTop.getRed());
    }

    @Test
    void statusBadgeRendererRendersWhiteBlueBadgesCleanly() {
        StatusBadgeRenderer renderer = new StatusBadgeRenderer();
        JTable dummy = new JTable();
        String[] statuses = {
            "Sangat Baik", "Baik", "Cukup", "Kurang", "Sangat Kurang",
            "FINAL", "DRAFT", "BENEFIT", "Admin", "Manajer", "Aktif", "Nonaktif"
        };
        for (String s : statuses) {
            Component comp = renderer.getTableCellRendererComponent(dummy, s, false, false, 0, 0);
            assertNotNull(comp);
        }
    }
}
