package com.grandwhiz.spk.model;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Entitas record tabel {@code evaluation_periods} (Tabel 4.17).
 */
public record EvaluationPeriod(
        long id,
        String periodCode,
        String periodName,
        LocalDate startDate,
        LocalDate endDate,
        PeriodStatus status,
        Instant createdAt
) {
    public boolean isFinal() {
        return status == PeriodStatus.FINAL;
    }

    public String getDisplayLabel() {
        return periodCode + " - " + periodName + " (" + (status != null ? status.getCode() : "DRAFT") + ")";
    }

    @Override
    public String toString() {
        return getDisplayLabel();
    }
}
