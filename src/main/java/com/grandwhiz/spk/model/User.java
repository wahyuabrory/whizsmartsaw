package com.grandwhiz.spk.model;

import java.time.Instant;

/**
 * Entitas record tabel {@code users} (Tabel 4.17).
 */
public record User(
        long id,
        String username,
        String passwordHash,
        String fullName,
        Role role,
        boolean active,
        Instant createdAt
) {
    public String getRoleLabel() {
        return role != null ? role.getDisplayName() : Role.MANAGER.getDisplayName();
    }
}
