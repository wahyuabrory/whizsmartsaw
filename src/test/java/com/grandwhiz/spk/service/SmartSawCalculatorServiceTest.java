package com.grandwhiz.spk.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grandwhiz.spk.model.Criterion;
import com.grandwhiz.spk.model.CriterionType;
import com.grandwhiz.spk.model.EvaluationScore;
import com.grandwhiz.spk.model.ServiceAlternative;
import com.grandwhiz.spk.model.SmartSawCalculationOutput;
import com.grandwhiz.spk.model.SmartSawCalculationOutput.CriterionWeightRow;
import com.grandwhiz.spk.model.SmartSawCalculationOutput.RankedAlternativeRow;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.grandwhiz.spk.util.ValidationException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SmartSawCalculatorServiceTest {

    private SmartSawCalculatorService calculator;

    @BeforeEach
    void setUp() {
        calculator = new SmartSawCalculatorService();
    }

    @Test
    void calculateStandardSixByFiveScenarioMatchesManualFourDecimals() {
        List<Criterion> criteria = List.of(
                new Criterion(1, "C1", "Tangibles", "", CriterionType.BENEFIT, 25, 0.25, true),
                new Criterion(2, "C2", "Reliability", "", CriterionType.BENEFIT, 30, 0.30, true),
                new Criterion(3, "C3", "Responsiveness", "", CriterionType.BENEFIT, 20, 0.20, true),
                new Criterion(4, "C4", "Assurance", "", CriterionType.BENEFIT, 15, 0.15, true),
                new Criterion(5, "C5", "Empathy", "", CriterionType.BENEFIT, 10, 0.10, true));

        List<ServiceAlternative> alternatives = List.of(
                new ServiceAlternative(1, "A1", "Front Office", "", true),
                new ServiceAlternative(2, "A2", "Housekeeping", "", true),
                new ServiceAlternative(3, "A3", "Restoran & Sarapan", "", true),
                new ServiceAlternative(4, "A4", "Room Service 24 Jam", "", true),
                new ServiceAlternative(5, "A5", "Rekreasi & Kebugaran", "", true),
                new ServiceAlternative(6, "A6", "Meeting & Banquet", "", true));

        double[][] matrix = {
                {4.50, 4.40, 4.60, 4.50, 4.20},
                {4.80, 4.70, 4.40, 4.60, 4.50},
                {4.20, 4.10, 4.00, 4.30, 4.10},
                {3.80, 3.50, 3.20, 3.90, 3.60},
                {4.00, 3.90, 3.80, 4.00, 3.90},
                {4.40, 4.30, 4.20, 4.40, 4.30}
        };

        List<EvaluationScore> scores = buildScores(alternatives, criteria, matrix);
        SmartSawCalculationOutput output = calculator.calculate(criteria, alternatives, scores);

        double sumW = output.getSmartWeights().stream().mapToDouble(CriterionWeightRow::getNormalizedWeight).sum();
        assertEquals("1.0000", NumberFormatUtil.formatDecimal4(sumW));

        // Verifikasi nilai maksimum per kolom (BENEFIT)
        assertEquals(4.80, output.getColumnExtremes()[0], 1e-9);
        assertEquals(4.70, output.getColumnExtremes()[1], 1e-9);
        assertEquals(4.60, output.getColumnExtremes()[2], 1e-9);
        assertEquals(4.60, output.getColumnExtremes()[3], 1e-9);
        assertEquals(4.50, output.getColumnExtremes()[4], 1e-9);

        List<RankedAlternativeRow> ranked = output.getRankedAlternatives();
        assertEquals(6, ranked.size());

        // Rank 1: A2 (0.9913) — C3 (4.40 / 4.60 = 0.9565) adalah dimensi paling lemah pada A2
        assertEquals("A2", ranked.get(0).getAlternative().getCode());
        assertEquals(1, ranked.get(0).getRankPosition());
        assertEquals("Layanan Unggulan", ranked.get(0).getStatusLabel());
        assertEquals("0.9913", NumberFormatUtil.formatDecimal4(ranked.get(0).getPreferenceScore()));
        assertEquals("C3", ranked.get(0).getWeakestCriterionCode());

        // Rank 2: A1 (0.9553)
        assertEquals("A1", ranked.get(1).getAlternative().getCode());
        assertEquals(2, ranked.get(1).getRankPosition());
        assertEquals("Performa Baik", ranked.get(1).getStatusLabel());
        assertEquals("0.9553", NumberFormatUtil.formatDecimal4(ranked.get(1).getPreferenceScore()));

        // Rank 3: A6 (0.9253)
        assertEquals("A6", ranked.get(2).getAlternative().getCode());
        assertEquals(3, ranked.get(2).getRankPosition());
        assertEquals("Performa Baik", ranked.get(2).getStatusLabel());
        assertEquals("0.9253", NumberFormatUtil.formatDecimal4(ranked.get(2).getPreferenceScore()));

        // Rank 4: A3 (0.8857)
        assertEquals("A3", ranked.get(3).getAlternative().getCode());
        assertEquals(4, ranked.get(3).getRankPosition());
        assertEquals("Perlu Pemantauan", ranked.get(3).getStatusLabel());
        assertEquals("0.8857", NumberFormatUtil.formatDecimal4(ranked.get(3).getPreferenceScore()));

        // Rank 5: A5 (0.8396)
        assertEquals("A5", ranked.get(4).getAlternative().getCode());
        assertEquals(5, ranked.get(4).getRankPosition());
        assertEquals("Perlu Pemantauan", ranked.get(4).getStatusLabel());
        assertEquals("0.8396", NumberFormatUtil.formatDecimal4(ranked.get(4).getPreferenceScore()));

        // Rank 6: A4 (0.7676) — Prioritas Utama Perbaikan dengan dimensi C3 terlemah (3.20)
        assertEquals("A4", ranked.get(5).getAlternative().getCode());
        assertEquals(6, ranked.get(5).getRankPosition());
        assertEquals("Prioritas Utama Perbaikan", ranked.get(5).getStatusLabel());
        assertEquals("0.7676", NumberFormatUtil.formatDecimal4(ranked.get(5).getPreferenceScore()));
        assertEquals("C3", ranked.get(5).getWeakestCriterionCode());
        assertEquals(3.20, ranked.get(5).getWeakestCriterionScore(), 1e-9);
    }

    @Test
    void calculateMixedBenefitAndCostCriteria() {
        List<Criterion> criteria = List.of(
                new Criterion(1, "C1", "Kualitas", "", CriterionType.BENEFIT, 60, 0.60, true),
                new Criterion(2, "C2", "Waktu Antre (Cost)", "", CriterionType.COST, 40, 0.40, true));

        List<ServiceAlternative> alternatives = List.of(
                new ServiceAlternative(1, "A1", "Unit 1", "", true),
                new ServiceAlternative(2, "A2", "Unit 2", "", true));

        // A1: C1=4.0 (R=0.80), C2=2.0 (min=2.0, R=1.00) -> V = 0.6*0.8 + 0.4*1.0 = 0.8800
        // A2: C1=5.0 (R=1.00), C2=4.0 (min=2.0, R=0.50) -> V = 0.6*1.0 + 0.4*0.5 = 0.8000 (weakest C2)
        double[][] matrix = {
                {4.00, 2.00},
                {5.00, 4.00}
        };

        SmartSawCalculationOutput output = calculator.calculate(
                criteria, alternatives, buildScores(alternatives, criteria, matrix));

        assertEquals(5.00, output.getColumnExtremes()[0], 1e-9);
        assertEquals(2.00, output.getColumnExtremes()[1], 1e-9);

        RankedAlternativeRow r1 = output.getRankedAlternatives().get(0);
        RankedAlternativeRow r2 = output.getRankedAlternatives().get(1);
        assertEquals("A1", r1.getAlternative().getCode());
        assertEquals("0.8800", NumberFormatUtil.formatDecimal4(r1.getPreferenceScore()));
        assertEquals("C1", r1.getWeakestCriterionCode());

        assertEquals("A2", r2.getAlternative().getCode());
        assertEquals("0.8000", NumberFormatUtil.formatDecimal4(r2.getPreferenceScore()));
        assertEquals("C2", r2.getWeakestCriterionCode());
        assertEquals("Prioritas Utama Perbaikan", r2.getStatusLabel());
    }

    @Test
    void tieBreakerUsesAverageRawScoreThenAlternativeCode() {
        List<Criterion> criteria = List.of(
                new Criterion(1, "C1", "K1", "", CriterionType.BENEFIT, 50, 0.50, true),
                new Criterion(2, "C2", "K2", "", CriterionType.BENEFIT, 50, 0.50, true));

        List<ServiceAlternative> alternatives = List.of(
                new ServiceAlternative(1, "A2", "Unit 2", "", true),
                new ServiceAlternative(2, "A1", "Unit 1", "", true),
                new ServiceAlternative(3, "A3", "Unit 3", "", true));

        // Seluruh sel sama -> V identik & avgRaw identik -> urut kode A1, A2, A3
        double[][] matrix = {
                {4.00, 4.00},
                {4.00, 4.00},
                {4.00, 4.00}
        };

        SmartSawCalculationOutput output = calculator.calculate(
                criteria, alternatives, buildScores(alternatives, criteria, matrix));
        assertEquals("A1", output.getRankedAlternatives().get(0).getAlternative().getCode());
        assertEquals("A2", output.getRankedAlternatives().get(1).getAlternative().getCode());
        assertEquals("A3", output.getRankedAlternatives().get(2).getAlternative().getCode());
    }

    @Test
    void validationRejectsIncompleteMatrixOutOfRangeScoresAndZeroWeight() {
        List<Criterion> criteria = List.of(
                new Criterion(1, "C1", "K1", "", CriterionType.BENEFIT, 20, 0.5, true),
                new Criterion(2, "C2", "K2", "", CriterionType.BENEFIT, 20, 0.5, true));
        List<ServiceAlternative> alts = List.of(
                new ServiceAlternative(1, "A1", "U1", "", true),
                new ServiceAlternative(2, "A2", "U2", "", true));

        // Bobot nol ditolak
        List<Criterion> zeroWeight = List.of(
                new Criterion(1, "C1", "K1", "", CriterionType.BENEFIT, 0, 0.0, true),
                new Criterion(2, "C2", "K2", "", CriterionType.BENEFIT, 20, 1.0, true));
        assertThrows(ValidationException.class, () -> calculator.normalizeSmartWeights(zeroWeight));

        // Alternatif kurang dari 2 ditolak
        assertThrows(ValidationException.class, () -> calculator.calculate(criteria, List.of(alts.get(0)), List.of()));

        // Sel matriks tidak lengkap ditolak
        List<EvaluationScore> incomplete = List.of(
                new EvaluationScore(0, 1, 1, 1, 4.0, 1),
                new EvaluationScore(0, 1, 1, 2, 4.0, 1),
                new EvaluationScore(0, 1, 2, 1, 4.0, 1));
        assertThrows(ValidationException.class, () -> calculator.calculate(criteria, alts, incomplete));

        // Skor di luar rentang 1.00 - 5.00 ditolak
        double[][] outOfRange = {{4.0, 5.20}, {3.5, 4.0}};
        assertThrows(ValidationException.class, () ->
                calculator.calculate(criteria, alts, buildScores(alts, criteria, outOfRange)));
    }

    @Test
    void performanceUnder500MsFor50x10Matrix() {
        List<Criterion> criteria = new ArrayList<>();
        for (int j = 1; j <= 10; j++) {
            criteria.add(new Criterion(j, "C" + j, "Kriteria " + j, "", CriterionType.BENEFIT, 10 + j, 0.1, true));
        }
        List<ServiceAlternative> alts = new ArrayList<>();
        List<EvaluationScore> scores = new ArrayList<>();
        for (int i = 1; i <= 50; i++) {
            alts.add(new ServiceAlternative(i, String.format("A%02d", i), "Layanan " + i, "", true));
            for (int j = 1; j <= 10; j++) {
                double val = 2.5 + ((i + j) % 25) * 0.1;
                scores.add(new EvaluationScore(0, 1, i, j, Math.min(5.0, val), 30));
            }
        }

        long startNs = System.nanoTime();
        SmartSawCalculationOutput output = calculator.calculate(criteria, alts, scores);
        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;

        assertEquals(50, output.getRankedAlternatives().size());
        assertTrue(elapsedMs < 500, "Perhitungan 50x10 memakan waktu " + elapsedMs + " ms (batas < 500 ms)");
    }

    @Test
    void snapshotCodecRoundTripWithSpecialCharacters() {
        List<CriterionWeightRow> rows = List.of(
                new CriterionWeightRow(
                        new Criterion(1, "C1", "Tangibles \"Bukti Fisik\" & Lobby", "", CriterionType.BENEFIT, 35.5, 0.355, true),
                        35.5,
                        0.355),
                new CriterionWeightRow(
                        new Criterion(2, "C2", "Reliability\\Konsistensi", "", CriterionType.COST, 64.5, 0.645, true),
                        64.5,
                        0.645));

        String json = SmartWeightSnapshotCodec.encode(rows);
        List<Criterion> decoded = SmartWeightSnapshotCodec.decode(json);

        assertEquals(2, decoded.size());
        assertEquals("C1", decoded.get(0).getCode());
        assertEquals("Tangibles \"Bukti Fisik\" & Lobby", decoded.get(0).getName());
        assertEquals(CriterionType.BENEFIT, decoded.get(0).getType());
        assertEquals(0.355, decoded.get(0).getNormalizedWeight(), 1e-9);

        assertEquals("C2", decoded.get(1).getCode());
        assertEquals("Reliability\\Konsistensi", decoded.get(1).getName());
        assertEquals(CriterionType.COST, decoded.get(1).getType());
        assertEquals(0.645, decoded.get(1).getNormalizedWeight(), 1e-9);
    }

    private List<EvaluationScore> buildScores(
            List<ServiceAlternative> alternatives,
            List<Criterion> criteria,
            double[][] matrix) {
        List<EvaluationScore> scores = new ArrayList<>();
        for (int i = 0; i < alternatives.size(); i++) {
            for (int j = 0; j < criteria.size(); j++) {
                scores.add(new EvaluationScore(
                        0,
                        1L,
                        alternatives.get(i).getId(),
                        criteria.get(j).getId(),
                        matrix[i][j],
                        30));
            }
        }
        return scores;
    }
}
