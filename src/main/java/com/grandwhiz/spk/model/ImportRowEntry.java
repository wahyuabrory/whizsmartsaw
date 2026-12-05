package com.grandwhiz.spk.model;

/**
 * Satu baris hasil parsing berkas impor kuesioner (.csv / .xlsx) untuk kriteria dinamis beserta status validasinya.
 */
public record ImportRowEntry(
        int rowNumber,
        String respondentCode,
        String unitCode,
        int[] scores,
        boolean valid,
        String errorMessage
) {
    public ImportRowEntry {
        scores = scores == null ? new int[0] : scores.clone();
    }

    /**
     * Konstruktor kompatibilitas mundur Iterasi 1 untuk 5 kolom C1-C5.
     */
    public ImportRowEntry(
            int rowNumber,
            String respondentCode,
            String unitCode,
            int c1,
            int c2,
            int c3,
            int c4,
            int c5,
            boolean valid,
            String errorMessage) {
        this(rowNumber, respondentCode, unitCode, new int[]{c1, c2, c3, c4, c5}, valid, errorMessage);
    }

    public int c1() { return scoreAt(0); }
    public int c2() { return scoreAt(1); }
    public int c3() { return scoreAt(2); }
    public int c4() { return scoreAt(3); }
    public int c5() { return scoreAt(4); }

    public int scoreAt(int index) {
        return (index >= 0 && index < scores.length) ? scores[index] : 0;
    }

    public int[] scoresArray() {
        return scores.clone();
    }

    public String formatScoreSummary() {
        if (scores.length == 0) {
            return "-";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < scores.length; i++) {
            if (i > 0) sb.append(" | ");
            sb.append(scores[i]);
        }
        return sb.toString();
    }
}
