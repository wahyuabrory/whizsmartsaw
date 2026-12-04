package com.grandwhiz.spk.model;

/**
 * Entitas record tabel {@code saw_calculation_details} (Tabel 4.17).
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
        String qualityCategory,
        String weakestCriteriaCode
) {
    public double overallMeanXij() {
        return (avgC1 + avgC2 + avgC3 + avgC4 + avgC5) / 5.0;
    }

    public double[] averagesArray() {
        return new double[]{avgC1, avgC2, avgC3, avgC4, avgC5};
    }

    public double[] normalizedArray() {
        return new double[]{normC1, normC2, normC3, normC4, normC5};
    }
}
