package com.grandwhiz.spk.service;

import com.grandwhiz.spk.dao.UserDao;
import com.grandwhiz.spk.model.Role;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.SessionContext;
import com.grandwhiz.spk.util.ValidationException;
import java.util.List;
import java.util.Objects;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Layanan manajemen akun pengguna (ADMIN) dan perubahan kata sandi mandiri.
 */
public class UserService {

    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final int BCRYPT_COST = 10;

    private final UserDao userDao;

    public UserService(UserDao userDao) {
        this.userDao = Objects.requireNonNull(userDao, "UserDao tidak boleh null");
    }

    public List<User> listAllUsers() {
        AuthorizationGuard.requireAdmin();
        return userDao.findAll();
    }

    public User createUser(String username, String fullName, String rawPassword, Role role) {
        AuthorizationGuard.requireAdmin();

        String cleanUsername = validateUsername(username);
        String cleanFullName = validateFullName(fullName);
        validatePasswordStrength(rawPassword);
        if (role == null) {
            throw new ValidationException("Peran pengguna wajib dipilih.");
        }

        if (userDao.findByUsername(cleanUsername).isPresent()) {
            throw new ValidationException("Username '" + cleanUsername + "' sudah digunakan.");
        }

        User user = new User();
        user.setUsername(cleanUsername);
        user.setFullName(cleanFullName);
        user.setPasswordHash(BCrypt.hashpw(rawPassword, BCrypt.gensalt(BCRYPT_COST)));
        user.setRole(role);
        user.setActive(true);

        User saved = userDao.insert(user);
        AppEventBus.publish(EventType.USERS_UPDATED);
        return saved;
    }

    public void updateUser(long userId, String fullName, Role role, boolean active) {
        User currentAdmin = AuthorizationGuard.requireAdmin();

        String cleanFullName = validateFullName(fullName);
        if (role == null) {
            throw new ValidationException("Peran pengguna wajib dipilih.");
        }

        User target = userDao.findById(userId)
                .orElseThrow(() -> new ValidationException("Akun pengguna tidak ditemukan."));

        if (target.getId() == currentAdmin.getId() && !active) {
            throw new ValidationException("Anda tidak dapat menonaktifkan akun yang sedang dipakai masuk.");
        }
        if (target.getRole() == Role.ADMIN && target.isActive()
                && (role != Role.ADMIN || !active)
                && userDao.countActiveAdmins() <= 1) {
            throw new ValidationException("Minimal satu akun ADMIN aktif harus tetap tersedia.");
        }

        target.setFullName(cleanFullName);
        target.setRole(role);
        target.setActive(active);
        userDao.update(target);

        if (target.getId() == currentAdmin.getId()) {
            SessionContext.setCurrentUser(userDao.findById(target.getId()).orElse(target));
        }
        AppEventBus.publish(EventType.USERS_UPDATED);
    }

    public void resetPassword(long userId, String newPassword) {
        AuthorizationGuard.requireAdmin();
        validatePasswordStrength(newPassword);

        userDao.findById(userId)
                .orElseThrow(() -> new ValidationException("Akun pengguna tidak ditemukan."));

        String newHash = BCrypt.hashpw(newPassword, BCrypt.gensalt(BCRYPT_COST));
        userDao.updatePasswordHash(userId, newHash);
    }

    public void setUserActive(long userId, boolean active) {
        User currentAdmin = AuthorizationGuard.requireAdmin();
        User target = userDao.findById(userId)
                .orElseThrow(() -> new ValidationException("Akun pengguna tidak ditemukan."));

        if (!active && target.getId() == currentAdmin.getId()) {
            throw new ValidationException("Anda tidak dapat menonaktifkan akun yang sedang dipakai masuk.");
        }
        if (!active && target.getRole() == Role.ADMIN && target.isActive() && userDao.countActiveAdmins() <= 1) {
            throw new ValidationException("Minimal satu akun ADMIN aktif harus tetap tersedia.");
        }

        userDao.setActive(userId, active);
        AppEventBus.publish(EventType.USERS_UPDATED);
    }

    public void changeOwnPassword(String oldPassword, String newPassword) {
        User current = AuthorizationGuard.requireAuthenticated();
        if (oldPassword == null || oldPassword.isBlank()) {
            throw new ValidationException("Kata sandi lama wajib diisi.");
        }
        validatePasswordStrength(newPassword);
        if (oldPassword.equals(newPassword)) {
            throw new ValidationException("Kata sandi baru harus berbeda dari kata sandi lama.");
        }

        User fresh = userDao.findById(current.getId())
                .orElseThrow(() -> new ValidationException("Akun pengguna tidak ditemukan."));

        if (!BCrypt.checkpw(oldPassword, fresh.getPasswordHash())) {
            throw new ValidationException("Kata sandi lama tidak sesuai.");
        }

        String newHash = BCrypt.hashpw(newPassword, BCrypt.gensalt(BCRYPT_COST));
        userDao.updatePasswordHash(fresh.getId(), newHash);
        fresh.setPasswordHash(newHash);
        SessionContext.setCurrentUser(fresh);
    }

    private String validateUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new ValidationException("Username wajib diisi.");
        }
        String trimmed = username.trim();
        if (trimmed.length() < 3 || trimmed.contains(" ")) {
            throw new ValidationException("Username minimal 3 karakter dan tidak boleh mengandung spasi.");
        }
        return trimmed;
    }

    private String validateFullName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            throw new ValidationException("Nama lengkap wajib diisi.");
        }
        return fullName.trim();
    }

    private void validatePasswordStrength(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException("Kata sandi minimal terdiri dari " + MIN_PASSWORD_LENGTH + " karakter.");
        }
    }
}
