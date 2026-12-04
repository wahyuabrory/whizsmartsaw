package com.grandwhiz.spk.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grandwhiz.spk.model.PeriodWeight;
import com.grandwhiz.spk.model.QualityCategory;
import com.grandwhiz.spk.model.SawCalculationDetail;
import com.grandwhiz.spk.model.SawCalculationRun;
import com.grandwhiz.spk.model.ServqualCriterion;
import com.grandwhiz.spk.model.SmartSawOutput;
import com.grandwhiz.spk.model.UnitRawAggregate;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.grandwhiz.spk.util.ValidationException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SmartSawCalculatorTest {

    private SmartSawCalculator calculator;
    private List<ServqualCriterion> criteria;

    @BeforeEach
    void setUp() {
        calculator = new SmartSawCalculator();
        criteria = List.of(
                new ServqualCriterion(1, "C1", "Tangibles", "BENEFIT", ""),
                new ServqualCriterion(2, "C2", "Reliability", "BENEFIT", ""),
                new ServqualCriterion(3, "C3", "Responsiveness", "BENEFIT", ""),
                new ServqualCriterion(4, "C4", "Assurance", "BENEFIT", ""),
                new ServqualCriterion(5, "C5", "Empathy", "BENEFIT", ""));
    }

    @Test
    void normalizesSmartWeights1to100AndRejectsOutOfRange() {
        List<PeriodWeight> weights = calculator.normalizeWeights(1L, criteria, new int[]{80, 95, 85, 75, 65});
        assertEquals(0.2000, weights.get(0).normalizedWeight(), 1e-6);
        assertEquals(0.2375, weights.get(1).normalizedWeight(), 1e-6);
        assertEquals(0.2125, weights.get(2).normalizedWeight(), 1e-6);
        assertEquals(0.1875, weights.get(3).normalizedWeight(), 1e-6);
        assertEquals(0.1625, weights.get(4).normalizedWeight(), 1e-6);

        double sum = weights.stream().mapToDouble(PeriodWeight::normalizedWeight).sum();
        assertEquals(1.0, sum, 1e-9);

        assertThrows(ValidationException.class,
                () -> calculator.normalizeWeights(1L, criteria, new int[]{0, 95, 85, 75, 65}));
        assertThrows(ValidationException.class,
                () -> calculator.normalizeWeights(1L, criteria, new int[]{80, 101, 85, 75, 65}));
    }

    @Test
    void calculatesBab4ScenarioWithExactWeightsRankingAndQualityCategories() {
        List<PeriodWeight> weights = calculator.normalizeWeights(1L, criteria, new int[]{80, 95, 85, 75, 65});
        // Rata-rata Xij sesuai Tabel 4.9 pada BAB IV (N=50 responden)
        List<UnitRawAggregate> units = List.of(
                new UnitRawAggregate(1, "A1", "Pelayanan Front Office", 50, 4.22, 4.20, 4.18, 4.36, 4.40),
                new UnitRawAggregate(2, "A2", "Pelayanan Kamar dan Housekeeping", 50, 3.66, 3.78, 3.80, 4.02, 3.80),
                new UnitRawAggregate(3, "A3", "Pelayanan Restoran dan Sarapan", 50, 4.10, 4.36, 3.92, 4.24, 4.20),
                new UnitRawAggregate(4, "A4", "Pelayanan Room Service 24 Jam", 50, 3.42, 3.34, 3.02, 3.50, 3.50),
                new UnitRawAggregate(5, "A5", "Pelayanan Fasilitas Rekreasi dan Kebugaran", 50, 3.56, 3.60, 3.80, 3.96, 3.84),
                new UnitRawAggregate(6, "A6", "Pelayanan Ruang Pertemuan dan Banquet", 50, 3.82, 4.18, 3.90, 4.28, 4.26));

        SawCalculationRun run = new SawCalculationRun(1L, 1L, 1L, "Admin", Instant.now(), true, "BAB IV");
        SmartSawOutput out = calculator.calculate(units, weights, run);

        List<SawCalculationDetail> ranked = out.rankedDetails();
        assertEquals(6, ranked.size());
        assertEquals("A1", ranked.get(0).unitCode());
        assertEquals(1, ranked.get(0).rankPosition());
        assertEquals("Sangat Baik", ranked.get(0).qualityCategory());
        assertEquals("C3", ranked.get(0).weakestCriteriaCode());

        assertEquals("A4", ranked.get(5).unitCode());
        assertEquals(6, ranked.get(5).rankPosition());
        assertEquals("Cukup", ranked.get(5).qualityCategory());
        assertEquals("C3", ranked.get(5).weakestCriteriaCode());

        assertTrue(ranked.get(0).preferenceScore() > ranked.get(1).preferenceScore());
        assertEquals(4.22, out.columnMaxValues()[0], 1e-6);
        assertEquals(4.36, out.columnMaxValues()[1], 1e-6);
    }

    @Test
    void enforcesTieBreakingAndUnequalRespondentCounts() {
        List<PeriodWeight> weights = calculator.normalizeWeights(1L, criteria, new int[]{80, 95, 85, 75, 65});
        List<UnitRawAggregate> units = List.of(
                new UnitRawAggregate(1, "A1", "Unit A", 12, 4.00, 4.00, 4.00, 4.00, 4.00),
                new UnitRawAggregate(2, "A2", "Unit B", 3, 4.00, 4.00, 4.00, 4.00, 4.00),
                new UnitRawAggregate(3, "A3", "Unit C", 5, 3.00, 3.50, 3.00, 3.00, 4.00));

        SmartSawOutput out = calculator.calculate(units, weights, null);
        // Pada A3, C1=C3=C4=3.00 terendah; bobot terbesar antara C1(0.20), C3(0.2125), C4(0.1875) adalah C3
        SawCalculationDetail dA3 = out.rankedDetails().stream()
                .filter(d -> "A3".equals(d.unitCode())).findFirst().orElseThrow();
        assertEquals("C3", dA3.weakestCriteriaCode());
    }

    @Test
    void rejectsIncompleteUnitsAndMapsAllQualityCategoryBoundaries() {
        List<PeriodWeight> weights = calculator.normalizeWeights(1L, criteria, new int[]{20, 20, 20, 20, 20});
        List<UnitRawAggregate> missingResp = List.of(
                new UnitRawAggregate(1, "A1", "Unit 1", 5, 4, 4, 4, 4, 4),
                new UnitRawAggregate(2, "A2", "Unit 2", 0, 0, 0, 0, 0, 0));
        assertThrows(ValidationException.class, () -> calculator.calculate(missingResp, weights, null));

        assertEquals(QualityCategory.SANGAT_BAIK, QualityCategory.fromScore(4.21));
        assertEquals(QualityCategory.BAIK, QualityCategory.fromScore(4.20));
        assertEquals(QualityCategory.BAIK, QualityCategory.fromScore(3.41));
        assertEquals(QualityCategory.CUKUP, QualityCategory.fromScore(3.40));
        assertEquals(QualityCategory.CUKUP, QualityCategory.fromScore(2.61));
        assertEquals(QualityCategory.KURANG, QualityCategory.fromScore(2.60));
        assertEquals(QualityCategory.KURANG, QualityCategory.fromScore(1.81));
        assertEquals(QualityCategory.SANGAT_KURANG, QualityCategory.fromScore(1.80));
        assertEquals("1.0000", NumberFormatUtil.formatDecimal4(1.0));
    }
}
