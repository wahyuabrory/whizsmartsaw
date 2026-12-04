package com.grandwhiz.spk.model;

/**
 * Entitas record tabel {@code survey_scores} (Tabel 4.17).
 */
public record SurveyScore(
        long id,
        long respondentId,
        long serviceUnitId,
        long criteriaId,
        int score
) {
}
