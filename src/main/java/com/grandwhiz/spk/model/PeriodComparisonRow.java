package com.grandwhiz.spk.model;

/**
 * Baris perbandingan hasil antara dua periode FINAL pada layar Riwayat & Laporan.
 */
public record PeriodComparisonRow(
        String unitCode,
        String unitName,
        Double firstScore,
        Integer firstRank,
        Double secondScore,
        Integer secondRank,
        Double deltaScore
) {
}
