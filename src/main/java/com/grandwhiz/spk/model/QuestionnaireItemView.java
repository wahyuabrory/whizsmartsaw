package com.grandwhiz.spk.model;

/**
 * DTO tampilan gabungan butir kuesioner dengan kode unit dan kode/nama dimensi SERVQUAL.
 */
public record QuestionnaireItemView(
        long id,
        long serviceUnitId,
        String unitCode,
        String unitName,
        long criteriaId,
        String criteriaCode,
        String criteriaName,
        String itemCode,
        String aspectStatement,
        boolean active
) {
}
