package com.grandwhiz.spk.model;

/**
 * Satu baris hasil parsing berkas impor kuesioner (.csv / .xlsx) beserta status validasinya.
 */
public record ImportRowEntry(
        int rowNumber,
        String respondentCode,
        String unitCode,
        int c1,
        int c2,
        int c3,
        int c4,
        int c5,
        boolean valid,
        String errorMessage
) {
    public int[] scoresArray() {
        return new int[]{c1, c2, c3, c4, c5};
    }
}
