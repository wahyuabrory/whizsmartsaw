package com.grandwhiz.spk.service;

import com.grandwhiz.spk.dao.UserDao;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.util.SessionContext;
import com.grandwhiz.spk.util.ValidationException;
import java.util.Objects;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Layanan autentikasi pengguna lokal berbasis BCrypt dan SessionContext.
 */
public class AuthService {

    private final UserDao userDao;

    public AuthService(UserDao userDao) {
        this.userDao = Objects.requireNonNull(userDao, "UserDao tidak boleh null");
    }

    public User login(String username, String plainPassword) {
        if (username == null || username.isBlank()) {
            throw new ValidationException("Username wajib diisi.");
        }
        if (plainPassword == null || plainPassword.isBlank()) {
            throw new ValidationException("Kata sandi wajib diisi.");
        }

        User user = userDao.findByUsername(username.trim())
                .orElseThrow(() -> new ValidationException("Username atau kata sandi salah."));

        if (!user.isActive()) {
            throw new ValidationException("Akun pengguna ini sedang dinonaktifkan oleh Administrator.");
        }

        String hash = user.getPasswordHash();
        if (hash == null || hash.isBlank()) {
            throw new ValidationException("Konfigurasi kata sandi akun tidak valid.");
        }

        boolean matches;
        try {
            matches = BCrypt.checkpw(plainPassword, hash);
        } catch (IllegalArgumentException ex) {
            matches = false;
        }

        if (!matches) {
            throw new ValidationException("Username atau kata sandi salah.");
        }

        SessionContext.setCurrentUser(user);
        return user;
    }

    public void logout() {
        SessionContext.clear();
    }
}
