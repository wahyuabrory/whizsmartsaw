package com.grandwhiz.spk.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.grandwhiz.spk.model.Criterion;
import com.grandwhiz.spk.model.CriterionType;
import com.grandwhiz.spk.model.EvaluationScore;
import com.grandwhiz.spk.model.ServiceAlternative;
import com.grandwhiz.spk.model.SmartSawCalculationOutput;
import com.grandwhiz.spk.service.SmartSawCalculatorService;
import com.grandwhiz.spk.ui.component.ServiceScoreChartPanel;
import com.grandwhiz.spk.ui.component.StatusBadgeRenderer;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JTable;
import org.jfree.chart.JFreeChart;
import org.junit.jupiter.api.Test;

class UiComponentsSmokeTest {

    @Test
    void chartPanelGeneratesSortedHorizontalBarChart() {
        List<Criterion> criteria = List.of(
                new Criterion(1, "C1", "Tangibles", "", CriterionType.BENEFIT, 25, 0.25, true),
                new Criterion(2, "C2", "Reliability", "", CriterionType.BENEFIT, 30, 0.30, true),
                new Criterion(3, "C3", "Responsiveness", "", CriterionType.BENEFIT, 20, 0.20, true),
                new Criterion(4, "C4", "Assurance", "", CriterionType.BENEFIT, 15, 0.15, true),
                new Criterion(5, "C5", "Empathy", "", CriterionType.BENEFIT, 10, 0.10, true));

        List<ServiceAlternative> alts = List.of(
                new ServiceAlternative(1, "A1", "Front Office", "", true),
                new ServiceAlternative(2, "A2", "Housekeeping", "", true),
                new ServiceAlternative(3, "A3", "Restoran", "", true),
                new ServiceAlternative(4, "A4", "Room Service", "", true),
                new ServiceAlternative(5, "A5", "Rekreasi", "", true),
                new ServiceAlternative(6, "A6", "Banquet", "", true));

        double[][] matrix = {
                {4.50, 4.40, 4.60, 4.50, 4.20},
                {4.80, 4.70, 4.40, 4.60, 4.50},
                {4.20, 4.10, 4.00, 4.30, 4.10},
                {3.80, 3.50, 3.20, 3.90, 3.60},
                {4.00, 3.90, 3.80, 4.00, 3.90},
                {4.40, 4.30, 4.20, 4.40, 4.30}
        };
        List<EvaluationScore> scores = new ArrayList<>();
        for (int i = 0; i < alts.size(); i++) {
            for (int j = 0; j < criteria.size(); j++) {
                scores.add(new EvaluationScore(0, 1, alts.get(i).getId(), criteria.get(j).getId(), matrix[i][j], 20));
            }
        }

        SmartSawCalculationOutput output = new SmartSawCalculatorService().calculate(criteria, alts, scores);
        JFreeChart chart = ServiceScoreChartPanel.createChart(output);
        assertNotNull(chart);
        assertEquals(6, chart.getCategoryPlot().getDataset().getColumnCount());
        assertEquals("#1 A2 - Housekeeping", chart.getCategoryPlot().getDataset().getColumnKey(0));
        assertEquals("#6 A4 - Room Service", chart.getCategoryPlot().getDataset().getColumnKey(5));
    }

    @Test
    void statusBadgeRendererRendersAllSemanticStatuses() {
        StatusBadgeRenderer renderer = new StatusBadgeRenderer();
        JTable dummyTable = new JTable();
        String[] statuses = {
                "Layanan Unggulan",
                "Performa Baik",
                "Perlu Pemantauan",
                "Prioritas Utama Perbaikan",
                "BENEFIT",
                "COST",
                "ADMIN",
                "MANAJER",
                "Aktif",
                "Nonaktif"
        };
        for (String s : statuses) {
            Component comp = renderer.getTableCellRendererComponent(dummyTable, s, false, false, 0, 0);
            assertNotNull(comp);
        }
    }
}
