package com.grandwhiz.spk.model;

/**
 * Sumber entri data responden kuesioner pada tabel survey_respondents.
 */
public enum SourceType {
    MANUAL("MANUAL"),
    CSV("CSV"),
    XLSX("XLSX");

    private final String code;

    SourceType(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static SourceType fromCode(String raw) {
        if (raw == null) {
            return MANUAL;
        }
        String norm = raw.trim().toUpperCase();
        return switch (norm) {
            case "CSV" -> CSV;
            case "XLSX" -> XLSX;
            default -> MANUAL;
        };
    }
}
