package com.grandwhiz.spk.model;

/**
 * Entitas record tabel {@code period_weights} dengan tipe atribut kriteria (Benefit / Cost).
 */
public record PeriodWeight(
        long id,
        long periodId,
        long criteriaId,
        String criteriaCode,
        String criteriaName,
        String attributeType,
        int rawWeight,
        double normalizedWeight
) {
    public PeriodWeight {
        attributeType = "COST".equalsIgnoreCase(attributeType) ? "COST" : "BENEFIT";
    }

    public PeriodWeight(
            long id,
            long periodId,
            long criteriaId,
            String criteriaCode,
            String criteriaName,
            int rawWeight,
            double normalizedWeight) {
        this(id, periodId, criteriaId, criteriaCode, criteriaName, "BENEFIT", rawWeight, normalizedWeight);
    }

    public boolean isCost() {
        return "COST".equalsIgnoreCase(attributeType);
    }

    public boolean isBenefit() {
        return !isCost();
    }

    public String getAttributeLabel() {
        return isCost() ? "Cost" : "Benefit";
    }
}
