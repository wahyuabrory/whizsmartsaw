package com.grandwhiz.spk.model;

/**
 * Entitas record tabel {@code questionnaire_items} (Tabel 4.17).
 */
public record QuestionnaireItem(
        long id,
        long serviceUnitId,
        long criteriaId,
        String itemCode,
        String aspectStatement,
        boolean active
) {
}
