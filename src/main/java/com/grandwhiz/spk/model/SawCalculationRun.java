package com.grandwhiz.spk.model;

import java.time.Instant;

/**
 * Entitas record tabel {@code saw_calculation_runs} (Tabel 4.17).
 */
public record SawCalculationRun(
        long id,
        long periodId,
        long executedBy,
        String executedByName,
        Instant executedAt,
        boolean official,
        String notes
) {
}
