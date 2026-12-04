package com.grandwhiz.spk.model;

/**
 * Peran pengguna dalam otorisasi RBAC (Admin atau Manajer Hotel).
 */
public enum Role {
    ADMIN("ADMIN", "Admin"),
    MANAGER("MANAGER", "Manajer");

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

    public boolean isAdmin() {
        return this == ADMIN;
    }

    public static Role fromCode(String raw) {
        if (raw == null) {
            return MANAGER;
        }
        String norm = raw.trim().toUpperCase();
        if ("ADMIN".equals(norm)) {
            return ADMIN;
        }
        if ("MANAGER".equals(norm) || "MANAJER".equals(norm)) {
            return MANAGER;
        }
        throw new IllegalArgumentException("Role tidak dikenal: " + raw);
    }

    @Override
    public String toString() {
        return displayName;
    }
}
