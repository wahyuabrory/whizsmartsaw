package com.grandwhiz.spk.model;

/**
 * Pemetaan 5 Kategori Mutu Layanan Absolut berdasarkan Tabel 2.3 laporan skripsi.
 */
public enum QualityCategory {
    SANGAT_BAIK("Sangat Baik", 4.21, 5.00),
    BAIK("Baik", 3.41, 4.20),
    CUKUP("Cukup", 2.61, 3.40),
    KURANG("Kurang", 1.81, 2.60),
    SANGAT_KURANG("Sangat Kurang", 1.00, 1.80);

    private final String label;
    private final double minInclusive;
    private final double maxInclusive;

    QualityCategory(String label, double minInclusive, double maxInclusive) {
        this.label = label;
        this.minInclusive = minInclusive;
        this.maxInclusive = maxInclusive;
    }

    public String getLabel() {
        return label;
    }

    public double getMinInclusive() {
        return minInclusive;
    }

    public double getMaxInclusive() {
        return maxInclusive;
    }

    /**
     * Memetakan skor agregat (dibulatkan 2 desimal HALF_UP sesuai Tabel 2.3) ke kategori mutu.
     */
    public static QualityCategory fromScore(double score) {
        double rounded2 = Math.round(score * 100.0) / 100.0;
        if (rounded2 >= 4.21) {
            return SANGAT_BAIK;
        }
        if (rounded2 >= 3.41) {
            return BAIK;
        }
        if (rounded2 >= 2.61) {
            return CUKUP;
        }
        if (rounded2 >= 1.81) {
            return KURANG;
        }
        return SANGAT_KURANG;
    }
}
