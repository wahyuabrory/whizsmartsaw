package com.grandwhiz.spk.model;

/**
 * Snapshot nilai per kriteria dinamis pada tabel {@code saw_calculation_criterion_values} (Migrasi V3).
 */
public record SawCalculationCriterionValue(
        long id,
        long detailId,
        long criteriaId,
        String criteriaCode,
        String criteriaName,
        String attributeType,
        int rawWeight,
        double normalizedWeight,
        double avgScore,
        double normScore
) {
    public SawCalculationCriterionValue {
        attributeType = "COST".equalsIgnoreCase(attributeType) ? "COST" : "BENEFIT";
    }

    public boolean isCostAttribute() {
        return "COST".equalsIgnoreCase(attributeType);
    }

    public String getAttributeLabel() {
        return isCostAttribute() ? "Cost" : "Benefit";
    }
}
