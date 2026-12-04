package com.grandwhiz.spk.service;

import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.util.SessionContext;
import com.grandwhiz.spk.util.ValidationException;

/**
 * Penjaga otorisasi RBAC pada lapisan layanan untuk memisahkan aksi Admin dan Manajer.
 */
public final class AuthorizationGuard {

    private AuthorizationGuard() {
    }

    public static User requireLoggedIn() {
        User current = SessionContext.getCurrentUser();
        if (current == null) {
            throw new ValidationException("Sesi login tidak ditemukan. Silakan masuk terlebih dahulu.");
        }
        return current;
    }

    public static User requireAdmin() {
        User current = requireLoggedIn();
        if (current.role() == null || !current.role().isAdmin()) {
            throw new ValidationException("Akses ditolak: tindakan ini hanya tersedia untuk peran Admin.");
        }
        return current;
    }
}
