package com.grandwhiz.spk.model;

import java.time.Instant;

/**
 * Entitas record tabel {@code survey_respondents} (Tabel 4.17).
 */
public record SurveyRespondent(
        long id,
        long periodId,
        String respondentCode,
        Instant submittedAt,
        SourceType sourceType
) {
}
