package com.grandwhiz.spk.service;

import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.repository.UserRepository;
import com.grandwhiz.spk.util.SessionContext;
import com.grandwhiz.spk.util.ValidationException;
import java.util.Objects;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Layanan autentikasi login, logout, dan ganti password mandiri.
 */
public class AuthService {

    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = Objects.requireNonNull(userRepository, "UserRepository tidak boleh null");
    }

    public User login(String username, String password) {
        if (username == null || username.isBlank()) {
            throw new ValidationException("Username wajib diisi.");
        }
        if (password == null || password.isEmpty()) {
            throw new ValidationException("Password wajib diisi.");
        }

        String normalized = username.trim();
        User user = userRepository.findByUsername(normalized)
                .orElseThrow(() -> new ValidationException("Username atau password tidak sesuai."));

        if (!user.active()) {
            throw new ValidationException("Akun ini berstatus nonaktif. Hubungi Admin untuk mengaktifkan kembali.");
        }

        if (!BCrypt.checkpw(password, user.passwordHash())) {
            throw new ValidationException("Username atau password tidak sesuai.");
        }

        SessionContext.setCurrentUser(user);
        return user;
    }

    public void logout() {
        SessionContext.clear();
    }

    public void changeOwnPassword(String oldPassword, String newPassword, String confirmPassword) {
        User current = AuthorizationGuard.requireLoggedIn();
        if (oldPassword == null || oldPassword.isEmpty()) {
            throw new ValidationException("Password lama wajib diisi.");
        }
        if (!BCrypt.checkpw(oldPassword, current.passwordHash())) {
            throw new ValidationException("Password lama tidak sesuai.");
        }
        validatePasswordPair(newPassword, confirmPassword);

        String newHash = BCrypt.hashpw(newPassword, BCrypt.gensalt(10));
        userRepository.updatePasswordHash(current.id(), newHash);
        User updated = userRepository.findById(current.id()).orElse(current);
        SessionContext.setCurrentUser(updated);
    }

    public static void validatePasswordPair(String password, String confirmPassword) {
        if (password == null || password.length() < 6) {
            throw new ValidationException("Password baru minimal 6 karakter.");
        }
        if (confirmPassword == null || !password.equals(confirmPassword)) {
            throw new ValidationException("Konfirmasi password tidak sama.");
        }
    }
}
