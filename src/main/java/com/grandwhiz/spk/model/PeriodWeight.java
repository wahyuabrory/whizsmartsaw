package com.grandwhiz.spk.model;

/**
 * Entitas record tabel {@code period_weights} (Tabel 4.17).
 */
public record PeriodWeight(
        long id,
        long periodId,
        long criteriaId,
        String criteriaCode,
        String criteriaName,
        int rawWeight,
        double normalizedWeight
) {
}
