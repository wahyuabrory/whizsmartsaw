package com.grandwhiz.spk.model;

/**
 * Ringkasan kelengkapan responden per unit layanan aktif (syarat Ni >= 1) pada suatu periode.
 */
public record UnitCompletenessSummary(
        long serviceUnitId,
        String unitCode,
        String unitName,
        int respondentCount
) {
    public boolean isComplete() {
        return respondentCount >= 1;
    }
}
