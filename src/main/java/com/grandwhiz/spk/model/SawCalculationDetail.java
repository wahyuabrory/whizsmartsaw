package com.grandwhiz.spk.model;

import java.util.List;

/**
 * Entitas record tabel {@code saw_calculation_details} beserta rincian dinamis per kriteria (Migrasi V3).
 */
public record SawCalculationDetail(
        long id,
        long runId,
        long serviceUnitId,
        String unitCode,
        String unitNameSnapshot,
        int respondentCount,
        double avgC1,
        double avgC2,
        double avgC3,
        double avgC4,
        double avgC5,
        double normC1,
        double normC2,
        double normC3,
        double normC4,
        double normC5,
        double preferenceScore,
        int rankPosition,
        String weakestCriteriaCode,
        List<SawCalculationCriterionValue> criterionValues
) {
    public SawCalculationDetail {
        criterionValues = criterionValues == null ? List.of() : List.copyOf(criterionValues);
    }

    /**
     * Konstruktor kompatibilitas mundur Iterasi 1 tanpa list {@code criterionValues}.
     */
    public SawCalculationDetail(
            long id,
            long runId,
            long serviceUnitId,
            String unitCode,
            String unitNameSnapshot,
            int respondentCount,
            double avgC1,
            double avgC2,
            double avgC3,
            double avgC4,
            double avgC5,
            double normC1,
            double normC2,
            double normC3,
            double normC4,
            double normC5,
            double preferenceScore,
            int rankPosition,
            String weakestCriteriaCode) {
        this(id, runId, serviceUnitId, unitCode, unitNameSnapshot, respondentCount,
                avgC1, avgC2, avgC3, avgC4, avgC5,
                normC1, normC2, normC3, normC4, normC5,
                preferenceScore, rankPosition, weakestCriteriaCode, List.of());
    }

    public double overallMeanXij() {
        if (!criterionValues.isEmpty()) {
            double sum = 0.0;
            for (SawCalculationCriterionValue v : criterionValues) {
                sum += v.isCostAttribute() ? (6.0 - v.avgScore()) : v.avgScore();
            }
            return sum / criterionValues.size();
        }
        return (avgC1 + avgC2 + avgC3 + avgC4 + avgC5) / 5.0;
    }

    public double rawMeanXij() {
        if (!criterionValues.isEmpty()) {
            return criterionValues.stream().mapToDouble(SawCalculationCriterionValue::avgScore).average().orElse(0.0);
        }
        return (avgC1 + avgC2 + avgC3 + avgC4 + avgC5) / 5.0;
    }

    public double[] averagesArray() {
        if (!criterionValues.isEmpty()) {
            return criterionValues.stream().mapToDouble(SawCalculationCriterionValue::avgScore).toArray();
        }
        return new double[]{avgC1, avgC2, avgC3, avgC4, avgC5};
    }

    public double[] normalizedArray() {
        if (!criterionValues.isEmpty()) {
            return criterionValues.stream().mapToDouble(SawCalculationCriterionValue::normScore).toArray();
        }
        return new double[]{normC1, normC2, normC3, normC4, normC5};
    }
}
