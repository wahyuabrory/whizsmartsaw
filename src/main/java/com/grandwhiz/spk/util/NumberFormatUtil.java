package com.grandwhiz.spk.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * Utilitas pemformatan dan pembulatan angka baku (2 desimal skor Likert, 4 desimal bobot/SAW).
 */
public final class NumberFormatUtil {

    private NumberFormatUtil() {
    }

    public static String formatScore(double value) {
        return String.format(Locale.US, "%.2f", round(value, 2));
    }

    public static String formatDecimal4(double value) {
        return String.format(Locale.US, "%.4f", round(value, 4));
    }

    public static double round(double value, int scale) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new CalculationException("Nilai numerik tidak valid untuk pembulatan: " + value);
        }
        return BigDecimal.valueOf(value)
                .setScale(scale, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
