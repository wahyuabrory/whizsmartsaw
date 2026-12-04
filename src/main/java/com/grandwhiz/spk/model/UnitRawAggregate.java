package com.grandwhiz.spk.model;

/**
 * Agregat skor mentah responden per unit pelayanan sebelum normalisasi SAW.
 */
public record UnitRawAggregate(
        long serviceUnitId,
        String unitCode,
        String unitName,
        int respondentCount,
        double avgC1,
        double avgC2,
        double avgC3,
        double avgC4,
        double avgC5
) {
    public double[] averagesArray() {
        return new double[]{avgC1, avgC2, avgC3, avgC4, avgC5};
    }
}
