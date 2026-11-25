package com.grandwhiz.spk.model;

/**
 * Peran pengguna aplikasi SPK Grand Whiz.
 */
public enum Role {
    ADMIN("ADMIN", "Administrator (QA)"),
    MANAJER("MANAJER", "Manajemen Hotel");

    private final String code;
    private final String displayName;

    Role(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }
}
