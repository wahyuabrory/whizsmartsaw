package com.grandwhiz.spk.repository;

import com.grandwhiz.spk.model.Role;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.util.DataAccessException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Repository JDBC untuk tabel {@code users}.
 */
public class UserRepository {

    private static final String BASE_SELECT =
            "SELECT id, username, password_hash, full_name, role, is_active, created_at FROM users";

    private final DatabaseConfig dbConfig;

    public UserRepository(DatabaseConfig dbConfig) {
        this.dbConfig = Objects.requireNonNull(dbConfig, "DatabaseConfig tidak boleh null");
    }

    public List<User> findAll() {
        String sql = BASE_SELECT + " ORDER BY id ASC";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<User> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca daftar pengguna", ex);
        }
    }

    public Optional<User> findById(long id) {
        String sql = BASE_SELECT + " WHERE id = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mencari pengguna ID " + id, ex);
        }
    }

    public Optional<User> findByUsername(String username) {
        String sql = BASE_SELECT + " WHERE username = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mencari pengguna '" + username + "'", ex);
        }
    }

    public int countActiveAdmins() {
        String sql = "SELECT COUNT(*) FROM users WHERE role = 'ADMIN' AND is_active = 1";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal menghitung Admin aktif", ex);
        }
    }

    public User insert(String username, String passwordHash, String fullName, Role role, boolean active) {
        String sql = "INSERT INTO users (username, password_hash, full_name, role, is_active) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            ps.setString(3, fullName);
            ps.setString(4, role.getCode());
            ps.setInt(5, active ? 1 : 0);
            ps.executeUpdate();
            long newId;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new DataAccessException("Gagal memperoleh ID pengguna baru");
                }
                newId = keys.getLong(1);
            }
            return findById(newId).orElseThrow(() -> new DataAccessException("Pengguna baru tidak ditemukan"));
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal menambah pengguna '" + username + "': " + ex.getMessage(), ex);
        }
    }

    public User updateProfile(long userId, String fullName, Role role, boolean active) {
        String sql = "UPDATE users SET full_name = ?, role = ?, is_active = ? WHERE id = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, role.getCode());
            ps.setInt(3, active ? 1 : 0);
            ps.setLong(4, userId);
            ps.executeUpdate();
            return findById(userId).orElseThrow(() -> new DataAccessException("Pengguna tidak ditemukan"));
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal memperbarui pengguna ID " + userId, ex);
        }
    }

    public void updatePasswordHash(long userId, String passwordHash) {
        String sql = "UPDATE users SET password_hash = ? WHERE id = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setLong(2, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal memperbarui password pengguna ID " + userId, ex);
        }
    }

    public void setActive(long userId, boolean active) {
        String sql = "UPDATE users SET is_active = ? WHERE id = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, active ? 1 : 0);
            ps.setLong(2, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mengubah status aktif pengguna ID " + userId, ex);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("created_at");
        Instant createdAt = ts != null ? ts.toInstant() : Instant.now();
        return new User(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("full_name"),
                Role.fromCode(rs.getString("role")),
                rs.getInt("is_active") == 1,
                createdAt);
    }
}
