package com.grandwhiz.spk.model;

/**
 * Baris perbandingan hasil antara dua periode FINAL berbeda pada layar Perbandingan Periode.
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
    public String rankTrendText() {
        if (firstRank == null || secondRank == null) {
            return "-";
        }
        int diff = firstRank - secondRank; // pos = peringkat membaik (misal #3 -> #1 = +2)
        if (diff > 0) {
            return "Naik +" + diff;
        }
        if (diff < 0) {
            return "Turun " + diff;
        }
        return "Tetap";
    }
}
