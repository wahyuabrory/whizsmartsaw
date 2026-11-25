package com.grandwhiz.spk.model;

/**
 * Tipe atribut kriteria pada metode SAW.
 */
public enum CriterionType {
    BENEFIT("BENEFIT"),
    COST("COST");

    private final String code;

    CriterionType(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static CriterionType fromCode(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Tipe kriteria tidak boleh kosong");
        }
        String normalized = code.trim().toUpperCase();
        for (CriterionType type : values()) {
            if (type.code.equals(normalized)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Tipe kriteria tidak dikenal: " + code);
    }
}
