package com.grandwhiz.spk.dao;

import com.grandwhiz.spk.config.DatabaseManager;
import com.grandwhiz.spk.model.ServiceAlternative;
import com.grandwhiz.spk.util.DataAccessException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * DAO akses tabel service_alternatives (unit pelayanan hotel).
 */
public class ServiceAlternativeDao {

    private static final String BASE_SELECT =
            "SELECT id, code, name, description, is_active FROM service_alternatives";

    private final DatabaseManager dbManager;

    public ServiceAlternativeDao(DatabaseManager dbManager) {
        this.dbManager = Objects.requireNonNull(dbManager, "DatabaseManager tidak boleh null");
    }

    public List<ServiceAlternative> findAll() {
        return queryList(BASE_SELECT + " ORDER BY code ASC");
    }

    public List<ServiceAlternative> findAllActive() {
        return queryList(BASE_SELECT + " WHERE is_active = 1 ORDER BY code ASC");
    }

    public Optional<ServiceAlternative> findById(long id) {
        String sql = BASE_SELECT + " WHERE id = ?";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mencari alternatif layanan ID " + id, ex);
        }
    }

    public Optional<ServiceAlternative> findByCode(String code) {
        String sql = BASE_SELECT + " WHERE code = ?";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mencari alternatif layanan kode " + code, ex);
        }
    }

    public boolean isUsedInEvaluations(long alternativeId) {
        String sql = "SELECT 1 FROM evaluation_scores WHERE alternative_id = ? "
                + "UNION SELECT 1 FROM calculation_results WHERE alternative_id = ? LIMIT 1";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, alternativeId);
            ps.setLong(2, alternativeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal memeriksa keterpakaian alternatif ID " + alternativeId, ex);
        }
    }

    public ServiceAlternative insert(ServiceAlternative alternative) {
        String sql = "INSERT INTO service_alternatives (code, name, description, is_active) VALUES (?, ?, ?, ?)";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, alternative.getCode());
            ps.setString(2, alternative.getName());
            ps.setString(3, alternative.getDescription());
            ps.setInt(4, alternative.isActive() ? 1 : 0);
            ps.executeUpdate();
            alternative.setId(queryLastInsertRowId(conn));
            return alternative;
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal menambahkan alternatif layanan '" + alternative.getCode() + "'", ex);
        }
    }

    public void update(ServiceAlternative alternative) {
        String sql = "UPDATE service_alternatives SET code = ?, name = ?, description = ?, is_active = ? WHERE id = ?";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, alternative.getCode());
            ps.setString(2, alternative.getName());
            ps.setString(3, alternative.getDescription());
            ps.setInt(4, alternative.isActive() ? 1 : 0);
            ps.setLong(5, alternative.getId());
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException("Alternatif dengan ID " + alternative.getId() + " tidak ditemukan");
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal memperbarui alternatif layanan ID " + alternative.getId(), ex);
        }
    }

    public void setActive(long alternativeId, boolean active) {
        String sql = "UPDATE service_alternatives SET is_active = ? WHERE id = ?";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, active ? 1 : 0);
            ps.setLong(2, alternativeId);
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException("Alternatif dengan ID " + alternativeId + " tidak ditemukan");
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mengubah status aktif alternatif ID " + alternativeId, ex);
        }
    }

    private List<ServiceAlternative> queryList(String sql) {
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<ServiceAlternative> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca daftar alternatif layanan", ex);
        }
    }

    private long queryLastInsertRowId(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid()")) {
            if (rs.next()) {
                return rs.getLong(1);
            }
            throw new SQLException("Gagal mengambil last_insert_rowid() untuk service_alternatives");
        }
    }

    private ServiceAlternative mapRow(ResultSet rs) throws SQLException {
        ServiceAlternative a = new ServiceAlternative();
        a.setId(rs.getLong("id"));
        a.setCode(rs.getString("code"));
        a.setName(rs.getString("name"));
        a.setDescription(rs.getString("description"));
        a.setActive(rs.getInt("is_active") == 1);
        return a;
    }
}
