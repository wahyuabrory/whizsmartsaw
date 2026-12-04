package com.grandwhiz.spk.service;

import com.grandwhiz.spk.model.Role;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.repository.UserRepository;
import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.SessionContext;
import com.grandwhiz.spk.util.ValidationException;
import java.util.List;
import java.util.Objects;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Layanan manajemen akun pengguna (khusus peran Admin).
 */
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = Objects.requireNonNull(userRepository, "UserRepository tidak boleh null");
    }

    public List<User> listAllUsers() {
        AuthorizationGuard.requireAdmin();
        return userRepository.findAll();
    }

    public User createUser(String username, String fullName, String rawPassword, Role role) {
        AuthorizationGuard.requireAdmin();
        String normUser = validateUsername(username);
        String normName = validateFullName(fullName);
        if (rawPassword == null || rawPassword.length() < 6) {
            throw new ValidationException("Password pengguna minimal 6 karakter.");
        }
        if (role == null) {
            throw new ValidationException("Peran pengguna wajib dipilih.");
        }
        if (userRepository.findByUsername(normUser).isPresent()) {
            throw new ValidationException("Username '" + normUser + "' sudah terdaftar.");
        }

        String hash = BCrypt.hashpw(rawPassword, BCrypt.gensalt(10));
        User created = userRepository.insert(normUser, hash, normName, role, true);
        AppEventBus.publish(EventType.USERS_UPDATED);
        return created;
    }

    public User updateUser(long userId, String fullName, Role role, boolean active) {
        User actor = AuthorizationGuard.requireAdmin();
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ValidationException("Pengguna tidak ditemukan."));
        String normName = validateFullName(fullName);
        if (role == null) {
            throw new ValidationException("Peran pengguna wajib dipilih.");
        }
        if (!active && target.id() == actor.id()) {
            throw new ValidationException("Anda tidak dapat menonaktifkan akun yang sedang digunakan.");
        }
        boolean demotingOrDeactivatingAdmin = target.role() == Role.ADMIN
                && target.active()
                && (role != Role.ADMIN || !active);
        if (demotingOrDeactivatingAdmin && userRepository.countActiveAdmins() <= 1) {
            throw new ValidationException("Minimal satu akun Admin aktif harus dipertahankan di sistem.");
        }

        User updated = userRepository.updateProfile(userId, normName, role, active);
        if (actor.id() == updated.id()) {
            SessionContext.setCurrentUser(updated);
        }
        AppEventBus.publish(EventType.USERS_UPDATED);
        return updated;
    }

    public void resetPassword(long userId, String newPassword) {
        AuthorizationGuard.requireAdmin();
        if (newPassword == null || newPassword.length() < 6) {
            throw new ValidationException("Password baru minimal 6 karakter.");
        }
        userRepository.findById(userId)
                .orElseThrow(() -> new ValidationException("Pengguna tidak ditemukan."));
        String hash = BCrypt.hashpw(newPassword, BCrypt.gensalt(10));
        userRepository.updatePasswordHash(userId, hash);
        AppEventBus.publish(EventType.USERS_UPDATED);
    }

    public void setUserActive(long userId, boolean active) {
        User actor = AuthorizationGuard.requireAdmin();
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ValidationException("Pengguna tidak ditemukan."));
        if (!active && target.id() == actor.id()) {
            throw new ValidationException("Anda tidak dapat menonaktifkan akun yang sedang digunakan.");
        }
        if (!active && target.role() == Role.ADMIN && target.active() && userRepository.countActiveAdmins() <= 1) {
            throw new ValidationException("Minimal satu akun Admin aktif harus dipertahankan di sistem.");
        }
        userRepository.setActive(userId, active);
        AppEventBus.publish(EventType.USERS_UPDATED);
    }

    private static String validateUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new ValidationException("Username wajib diisi.");
        }
        String trimmed = username.trim().toLowerCase();
        if (!trimmed.matches("[a-z0-9._-]{3,40}")) {
            throw new ValidationException("Username harus 3-40 karakter huruf kecil, angka, titik, atau garis bawah.");
        }
        return trimmed;
    }

    private static String validateFullName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            throw new ValidationException("Nama lengkap wajib diisi.");
        }
        return fullName.trim();
    }
}
