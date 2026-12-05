package com.grandwhiz.spk.model;

/**
 * Entitas record tabel {@code servqual_criteria} dengan dukungan sifat BENEFIT / COST,
 * bobot bawaan ({@code default_weight} 1-100), status aktif, dan urutan tampil (Migrasi V3).
 */
public record ServqualCriterion(
        long id,
        String code,
        String name,
        String attributeType,
        int defaultWeight,
        boolean active,
        int sortOrder,
        String description
) {
    public ServqualCriterion {
        attributeType = "COST".equalsIgnoreCase(attributeType) ? "COST" : "BENEFIT";
        if (defaultWeight < 1 || defaultWeight > 100) {
            defaultWeight = 20;
        }
        if (sortOrder < 1) {
            sortOrder = 1;
        }
        description = description == null ? "" : description;
    }

    /**
     * Konstruktor kompatibilitas mundur Iterasi 1 (5 dimensi baku dengan defaultWeight=20, active=true).
     */
    public ServqualCriterion(long id, String code, String name, String attributeType, String description) {
        this(id, code, name, attributeType, 20, true, 1, description);
    }

    public boolean isBenefit() {
        return "BENEFIT".equalsIgnoreCase(attributeType);
    }

    public boolean isCost() {
        return "COST".equalsIgnoreCase(attributeType);
    }

    public String getAttributeLabel() {
        return isCost() ? "Cost" : "Benefit";
    }

    @Override
    public String toString() {
        return code + " - " + name;
    }
}
