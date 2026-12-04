package com.grandwhiz.spk.model;

import java.util.List;

/**
 * Keluaran terstruktur lengkap perhitungan integrasi SMART-SAW untuk ditampilkan di UI, disimpan ke DB, dan diekspor ke PDF.
 */
public record SmartSawOutput(
        SawCalculationRun runMeta,
        List<PeriodWeight> weights,
        double[] columnMaxValues,
        List<SawCalculationDetail> rankedDetails,
        double averagePreferenceScore
) {
    public SawCalculationDetail getTopRanked() {
        return rankedDetails.isEmpty() ? null : rankedDetails.getFirst();
    }

    public SawCalculationDetail getBottomRanked() {
        return rankedDetails.isEmpty() ? null : rankedDetails.getLast();
    }
}
