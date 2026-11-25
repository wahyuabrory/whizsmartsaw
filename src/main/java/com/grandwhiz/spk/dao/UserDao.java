package com.grandwhiz.spk.dao;

import com.grandwhiz.spk.config.DatabaseManager;
import com.grandwhiz.spk.model.Role;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.util.DataAccessException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * DAO akses tabel users melalui JDBC PreparedStatement.
 */
public class UserDao {

    private static final String BASE_SELECT =
            "SELECT id, username, full_name, password_hash, role, is_active, created_at FROM users";

    private final DatabaseManager dbManager;

    public UserDao(DatabaseManager dbManager) {
        this.dbManager = Objects.requireNonNull(dbManager, "DatabaseManager tidak boleh null");
    }

    public List<User> findAll() {
        String sql = BASE_SELECT + " ORDER BY id ASC";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<User> users = new ArrayList<>();
            while (rs.next()) {
                users.add(mapRow(rs));
            }
            return users;
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca daftar pengguna", ex);
        }
    }

    public Optional<User> findById(long id) {
        String sql = BASE_SELECT + " WHERE id = ?";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mencari pengguna berdasarkan ID " + id, ex);
        }
    }

    public Optional<User> findByUsername(String username) {
        String sql = BASE_SELECT + " WHERE username = ?";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mencari pengguna berdasarkan username", ex);
        }
    }

    public int countActiveAdmins() {
        String sql = "SELECT COUNT(*) FROM users WHERE role = 'ADMIN' AND is_active = 1";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal menghitung admin aktif", ex);
        }
    }

    public User insert(User user) {
        String sql = "INSERT INTO users (username, full_name, password_hash, role, is_active) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getFullName());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getRole().getCode());
            ps.setInt(5, user.isActive() ? 1 : 0);
            ps.executeUpdate();
            long generatedId = queryLastInsertRowId(conn);
            return findByIdOnConnection(conn, generatedId)
                    .orElseThrow(() -> new DataAccessException("Pengguna baru gagal dimuat setelah insert"));
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal menambahkan pengguna '" + user.getUsername() + "'", ex);
        }
    }

    public void update(User user) {
        String sql = "UPDATE users SET full_name = ?, role = ?, is_active = ? WHERE id = ?";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getRole().getCode());
            ps.setInt(3, user.isActive() ? 1 : 0);
            ps.setLong(4, user.getId());
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException("Pengguna dengan ID " + user.getId() + " tidak ditemukan");
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal memperbarui data pengguna ID " + user.getId(), ex);
        }
    }

    public void updatePasswordHash(long userId, String newPasswordHash) {
        String sql = "UPDATE users SET password_hash = ? WHERE id = ?";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPasswordHash);
            ps.setLong(2, userId);
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException("Pengguna dengan ID " + userId + " tidak ditemukan");
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal memperbarui kata sandi pengguna ID " + userId, ex);
        }
    }

    public void setActive(long userId, boolean active) {
        String sql = "UPDATE users SET is_active = ? WHERE id = ?";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, active ? 1 : 0);
            ps.setLong(2, userId);
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException("Pengguna dengan ID " + userId + " tidak ditemukan");
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mengubah status aktif pengguna ID " + userId, ex);
        }
    }

    private Optional<User> findByIdOnConnection(Connection conn, long id) throws SQLException {
        String sql = BASE_SELECT + " WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    private long queryLastInsertRowId(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid()")) {
            if (rs.next()) {
                return rs.getLong(1);
            }
            throw new SQLException("Gagal mengambil last_insert_rowid() untuk users");
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setUsername(rs.getString("username"));
        user.setFullName(rs.getString("full_name"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setRole(Role.fromCode(rs.getString("role")));
        user.setActive(rs.getInt("is_active") == 1);
        String createdAtStr = rs.getString("created_at");
        if (createdAtStr != null && !createdAtStr.isBlank()) {
            user.setCreatedAt(Instant.parse(createdAtStr));
        }
        return user;
    }
}
