package com.grandwhiz.spk.model;

/**
 * Status siklus hidup periode evaluasi layanan (DRAFT atau FINAL).
 */
public enum PeriodStatus {
    DRAFT("DRAFT", "DRAFT"),
    FINAL("FINAL", "FINAL");

    private final String code;
    private final String displayName;

    PeriodStatus(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isFinal() {
        return this == FINAL;
    }

    public static PeriodStatus fromCode(String raw) {
        if (raw == null) {
            return DRAFT;
        }
        return "FINAL".equalsIgnoreCase(raw.trim()) ? FINAL : DRAFT;
    }
}
