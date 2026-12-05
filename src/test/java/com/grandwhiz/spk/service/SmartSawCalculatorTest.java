package com.grandwhiz.spk.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grandwhiz.spk.model.PeriodWeight;
import com.grandwhiz.spk.model.SawCalculationDetail;
import com.grandwhiz.spk.model.SawCalculationRun;
import com.grandwhiz.spk.model.ServqualCriterion;
import com.grandwhiz.spk.model.SmartSawOutput;
import com.grandwhiz.spk.model.UnitRawAggregate;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.grandwhiz.spk.util.ValidationException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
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
    void calculatesBab4ScenarioWithExactWeightsAndRanking() {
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
        assertEquals("C3", ranked.get(0).weakestCriteriaCode());

        assertEquals("A4", ranked.get(5).unitCode());
        assertEquals(6, ranked.get(5).rankPosition());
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

        // Uji batas toleransi seri 1e-6: selisih > 1e-6 harus memprioritaskan Vi lebih besar
        List<UnitRawAggregate> nearTie = List.of(
                new UnitRawAggregate(1, "A1", "Unit Satu", 10, 4.0000, 4.0000, 4.0000, 4.0000, 4.0000),
                new UnitRawAggregate(2, "A2", "Unit Dua", 10, 3.9998, 4.0000, 4.0000, 4.0000, 4.0000));
        SmartSawOutput nearOut = calculator.calculate(nearTie, weights, null);
        assertEquals("A1", nearOut.getTopRanked().unitCode());
        assertEquals("A2", nearOut.getBottomRanked().unitCode());
    }

    @Test
    void rejectsIncompleteUnitsAndFormatsDecimal4() {
        List<PeriodWeight> weights = calculator.normalizeWeights(1L, criteria, new int[]{20, 20, 20, 20, 20});
        List<UnitRawAggregate> missingResp = List.of(
                new UnitRawAggregate(1, "A1", "Unit 1", 5, 4, 4, 4, 4, 4),
                new UnitRawAggregate(2, "A2", "Unit 2", 0, 0, 0, 0, 0, 0));
        assertThrows(ValidationException.class, () -> calculator.calculate(missingResp, weights, null));
        assertEquals("1.0000", NumberFormatUtil.formatDecimal4(1.0));
    }

    @Test
    void calculatesFlexibleThreeCriteriaAndSupportsDefaultWeights() {
        List<ServqualCriterion> threeCriteria = List.of(
                new ServqualCriterion(1, "C1", "Responsiveness", "BENEFIT", 60, true, 1, ""),
                new ServqualCriterion(2, "C2", "Assurance", "BENEFIT", 30, true, 2, ""),
                new ServqualCriterion(3, "C3", "Empathy", "BENEFIT", 10, true, 3, ""));

        List<PeriodWeight> defaultWeights = calculator.normalizeDefaultWeights(threeCriteria);
        assertEquals(3, defaultWeights.size());
        assertEquals(0.60, defaultWeights.get(0).normalizedWeight(), 1e-6);
        assertEquals(0.30, defaultWeights.get(1).normalizedWeight(), 1e-6);
        assertEquals(0.10, defaultWeights.get(2).normalizedWeight(), 1e-6);

        List<UnitRawAggregate> units = List.of(
                new UnitRawAggregate(1, "A1", "Unit Satu", 10, Map.of(1L, 4.0, 2L, 3.0, 3L, 5.0), new double[]{4.0, 3.0, 5.0}),
                new UnitRawAggregate(2, "A2", "Unit Dua", 10, Map.of(1L, 2.0, 2L, 4.0, 3L, 2.5), new double[]{2.0, 4.0, 2.5}),
                new UnitRawAggregate(3, "A3", "Unit Tiga", 10, Map.of(1L, 3.0, 2L, 2.0, 3L, 4.0), new double[]{3.0, 2.0, 4.0}));

        SmartSawOutput out = calculator.calculate(units, defaultWeights, null);
        assertEquals(3, out.columnMaxValues().length);
        assertEquals(4.0, out.columnMaxValues()[0], 1e-6);
        assertEquals(4.0, out.columnMaxValues()[1], 1e-6);
        assertEquals(5.0, out.columnMaxValues()[2], 1e-6);

        SawCalculationDetail top = out.getTopRanked();
        assertEquals("A1", top.unitCode());
        assertEquals(3, top.criterionValues().size());
        // Vi(A1) = 0.6*(4/4) + 0.3*(3/4) + 0.1*(5/5) = 0.6 + 0.225 + 0.1 = 0.9250
        assertEquals(0.9250, top.preferenceScore(), 1e-6);
    }

    @Test
    void calculatesMixedSixCriteriaWithCostNormalizationAndWeakestDetection() {
        List<ServqualCriterion> sixCriteria = List.of(
                new ServqualCriterion(1, "C1", "Tangibles", "BENEFIT", 80, true, 1, ""),
                new ServqualCriterion(2, "C2", "Reliability", "BENEFIT", 95, true, 2, ""),
                new ServqualCriterion(3, "C3", "Responsiveness", "BENEFIT", 85, true, 3, ""),
                new ServqualCriterion(4, "C4", "Assurance", "BENEFIT", 75, true, 4, ""),
                new ServqualCriterion(5, "C5", "Empathy", "BENEFIT", 65, true, 5, ""),
                new ServqualCriterion(6, "C6", "Waktu Tunggu", "COST", 100, true, 6, ""));

        // Total raw weight = 500 -> C6 normalizedWeight = 100/500 = 0.2000
        List<PeriodWeight> weights = calculator.normalizeDefaultWeights(sixCriteria);
        assertEquals(6, weights.size());
        assertEquals(0.20, weights.get(5).normalizedWeight(), 1e-6);

        List<UnitRawAggregate> units = List.of(
                new UnitRawAggregate(1, "A1", "Unit Cepat", 25,
                        Map.of(1L, 4.0, 2L, 4.0, 3L, 4.0, 4L, 4.0, 5L, 4.0, 6L, 2.0),
                        new double[]{4.0, 4.0, 4.0, 4.0, 4.0, 2.0}),
                new UnitRawAggregate(2, "A2", "Unit Antre", 25,
                        Map.of(1L, 4.0, 2L, 4.0, 3L, 4.0, 4L, 4.0, 5L, 4.0, 6L, 4.0),
                        new double[]{4.0, 4.0, 4.0, 4.0, 4.0, 4.0}));

        SmartSawOutput out = calculator.calculate(units, weights, null);
        // Pada kriteria COST (C6), ekstrem acuan = min = 2.0
        assertEquals(2.0, out.columnMaxValues()[5], 1e-6);

        SawCalculationDetail d1 = out.rankedDetails().get(0);
        SawCalculationDetail d2 = out.rankedDetails().get(1);
        assertEquals("A1", d1.unitCode());
        assertEquals(1.0000, d1.preferenceScore(), 1e-6);
        assertEquals("A2", d2.unitCode());
        // Rij(A2, C6) = 2.0 / 4.0 = 0.5 -> Vi(A2) = 0.8*1 + 0.2*0.5 = 0.9000
        assertEquals(0.9000, d2.preferenceScore(), 1e-6);
        assertEquals(0.5000, d2.criterionValues().get(5).normScore(), 1e-6);
        assertEquals("C6", d2.weakestCriteriaCode());
    }

    @Test
    void rejectsFewerThanTwoCriteria() {
        List<ServqualCriterion> oneOnly = List.of(criteria.getFirst());
        assertThrows(ValidationException.class,
                () -> calculator.normalizeWeights(1L, oneOnly, new int[]{80}));
    }
}
