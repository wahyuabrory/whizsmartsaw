package com.grandwhiz.spk.model;

/**
 * Entitas record tabel {@code servqual_criteria} (Tabel 4.17).
 * Lima dimensi SERVQUAL C1-C5 bersifat baku dengan tipe atribut BENEFIT terkunci.
 */
public record ServqualCriterion(
        long id,
        String code,
        String name,
        String attributeType,
        String description
) {
    public ServqualCriterion {
        if (attributeType == null || attributeType.isBlank()) {
            attributeType = "BENEFIT";
        }
    }

    @Override
    public String toString() {
        return code + " - " + name;
    }
}
