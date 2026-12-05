package com.grandwhiz.spk.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Agregat skor mentah responden per unit pelayanan sebelum normalisasi SAW (mendukung kriteria dinamis >= 2).
 */
public record UnitRawAggregate(
        long serviceUnitId,
        String unitCode,
        String unitName,
        int respondentCount,
        Map<Long, Double> avgByCriteriaId,
        double[] orderedAverages
) {
    public UnitRawAggregate {
        avgByCriteriaId = avgByCriteriaId == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(avgByCriteriaId));
        orderedAverages = orderedAverages == null ? new double[0] : orderedAverages.clone();
    }

    /**
     * Konstruktor kompatibilitas mundur Iterasi 1 untuk 5 dimensi berurutan C1-C5.
     */
    public UnitRawAggregate(
            long serviceUnitId,
            String unitCode,
            String unitName,
            int respondentCount,
            double avgC1,
            double avgC2,
            double avgC3,
            double avgC4,
            double avgC5) {
        this(serviceUnitId, unitCode, unitName, respondentCount, Map.of(),
                new double[]{avgC1, avgC2, avgC3, avgC4, avgC5});
    }

    public double[] averagesArray() {
        return orderedAverages.clone();
    }

    public double[] averagesForWeights(List<PeriodWeight> weights) {
        double[] res = new double[weights.size()];
        for (int j = 0; j < weights.size(); j++) {
            long critId = weights.get(j).criteriaId();
            if (avgByCriteriaId.containsKey(critId)) {
                res[j] = avgByCriteriaId.get(critId);
            } else if (j < orderedAverages.length) {
                res[j] = orderedAverages[j];
            }
        }
        return res;
    }
}
