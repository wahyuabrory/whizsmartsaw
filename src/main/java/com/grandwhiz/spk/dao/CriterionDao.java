package com.grandwhiz.spk.dao;

import com.grandwhiz.spk.config.DatabaseManager;
import com.grandwhiz.spk.model.Criterion;
import com.grandwhiz.spk.model.CriterionType;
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
 * DAO akses tabel criteria (dimensi SERVQUAL & bobot SMART).
 */
public class CriterionDao {

    private static final String BASE_SELECT =
            "SELECT id, code, name, description, type, raw_weight, normalized_weight, is_active FROM criteria";

    private final DatabaseManager dbManager;

    public CriterionDao(DatabaseManager dbManager) {
        this.dbManager = Objects.requireNonNull(dbManager, "DatabaseManager tidak boleh null");
    }

    public List<Criterion> findAll() {
        return queryList(BASE_SELECT + " ORDER BY code ASC");
    }

    public List<Criterion> findAllActive() {
        return queryList(BASE_SELECT + " WHERE is_active = 1 ORDER BY code ASC");
    }

    public Optional<Criterion> findById(long id) {
        String sql = BASE_SELECT + " WHERE id = ?";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mencari kriteria ID " + id, ex);
        }
    }

    public Optional<Criterion> findByCode(String code) {
        String sql = BASE_SELECT + " WHERE code = ?";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mencari kriteria kode " + code, ex);
        }
    }

    public boolean isUsedInScores(long criterionId) {
        String sql = "SELECT 1 FROM evaluation_scores WHERE criterion_id = ? LIMIT 1";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, criterionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal memeriksa keterpakaian kriteria ID " + criterionId, ex);
        }
    }

    public Criterion insert(Criterion criterion) {
        return dbManager.executeInTransaction(conn -> insert(conn, criterion));
    }

    public Criterion insert(Connection conn, Criterion criterion) throws SQLException {
        String sql = "INSERT INTO criteria (code, name, description, type, raw_weight, normalized_weight, is_active) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, criterion.getCode());
            ps.setString(2, criterion.getName());
            ps.setString(3, criterion.getDescription());
            ps.setString(4, criterion.getType().getCode());
            ps.setDouble(5, criterion.getRawWeight());
            ps.setDouble(6, criterion.getNormalizedWeight());
            ps.setInt(7, criterion.isActive() ? 1 : 0);
            ps.executeUpdate();
            criterion.setId(queryLastInsertRowId(conn));
            return criterion;
        }
    }

    public void update(Criterion criterion) {
        dbManager.executeInTransaction(conn -> {
            update(conn, criterion);
            return null;
        });
    }

    public void update(Connection conn, Criterion criterion) throws SQLException {
        String sql = "UPDATE criteria SET code = ?, name = ?, description = ?, type = ?, "
                + "raw_weight = ?, normalized_weight = ?, is_active = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, criterion.getCode());
            ps.setString(2, criterion.getName());
            ps.setString(3, criterion.getDescription());
            ps.setString(4, criterion.getType().getCode());
            ps.setDouble(5, criterion.getRawWeight());
            ps.setDouble(6, criterion.getNormalizedWeight());
            ps.setInt(7, criterion.isActive() ? 1 : 0);
            ps.setLong(8, criterion.getId());
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException("Kriteria dengan ID " + criterion.getId() + " tidak ditemukan");
            }
        }
    }

    public void updateWeightsBatch(Connection conn, List<Criterion> criteria) throws SQLException {
        String sql = "UPDATE criteria SET raw_weight = ?, normalized_weight = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Criterion criterion : criteria) {
                ps.setDouble(1, criterion.getRawWeight());
                ps.setDouble(2, criterion.getNormalizedWeight());
                ps.setLong(3, criterion.getId());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public void setActive(long criterionId, boolean active) {
        dbManager.executeInTransaction(conn -> {
            setActive(conn, criterionId, active);
            return null;
        });
    }

    public void setActive(Connection conn, long criterionId, boolean active) throws SQLException {
        String sql = "UPDATE criteria SET is_active = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, active ? 1 : 0);
            ps.setLong(2, criterionId);
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException("Kriteria dengan ID " + criterionId + " tidak ditemukan");
            }
        }
    }

    private List<Criterion> queryList(String sql) {
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Criterion> result = new ArrayList<>();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca daftar kriteria", ex);
        }
    }

    private long queryLastInsertRowId(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid()")) {
            if (rs.next()) {
                return rs.getLong(1);
            }
            throw new SQLException("Gagal mengambil last_insert_rowid() untuk criteria");
        }
    }

    private Criterion mapRow(ResultSet rs) throws SQLException {
        Criterion c = new Criterion();
        c.setId(rs.getLong("id"));
        c.setCode(rs.getString("code"));
        c.setName(rs.getString("name"));
        c.setDescription(rs.getString("description"));
        c.setType(CriterionType.fromCode(rs.getString("type")));
        c.setRawWeight(rs.getDouble("raw_weight"));
        c.setNormalizedWeight(rs.getDouble("normalized_weight"));
        c.setActive(rs.getInt("is_active") == 1);
        return c;
    }
}
