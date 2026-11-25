package com.grandwhiz.spk.service;

import com.grandwhiz.spk.model.Role;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.util.SessionContext;
import com.grandwhiz.spk.util.ValidationException;

/**
 * Penjaga otorisasi berbasis peran pada Service Layer.
 */
public final class AuthorizationGuard {

    private AuthorizationGuard() {
    }

    public static User requireAuthenticated() {
        User current = SessionContext.getCurrentUser();
        if (current == null || !current.isActive()) {
            throw new ValidationException("Sesi login tidak ditemukan atau tidak aktif. Silakan masuk kembali.");
        }
        return current;
    }

    public static User requireAdmin() {
        User current = requireAuthenticated();
        if (current.getRole() != Role.ADMIN) {
            throw new ValidationException("Akses ditolak: tindakan ini hanya diizinkan untuk peran ADMIN.");
        }
        return current;
    }
}
