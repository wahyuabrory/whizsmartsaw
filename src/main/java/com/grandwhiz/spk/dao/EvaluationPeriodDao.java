package com.grandwhiz.spk.dao;

import com.grandwhiz.spk.config.DatabaseManager;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.util.DataAccessException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * DAO akses tabel evaluation_periods (periode evaluasi layanan hotel).
 */
public class EvaluationPeriodDao {

    private static final String BASE_SELECT =
            "SELECT id, period_code, title, start_date, end_date, is_active, calculated_at FROM evaluation_periods";

    private final DatabaseManager dbManager;

    public EvaluationPeriodDao(DatabaseManager dbManager) {
        this.dbManager = Objects.requireNonNull(dbManager, "DatabaseManager tidak boleh null");
    }

    public List<EvaluationPeriod> findAll() {
        String sql = BASE_SELECT + " ORDER BY start_date DESC, id DESC";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<EvaluationPeriod> periods = new ArrayList<>();
            while (rs.next()) {
                periods.add(mapRow(rs));
            }
            return periods;
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca daftar periode evaluasi", ex);
        }
    }

    public Optional<EvaluationPeriod> findById(long id) {
        String sql = BASE_SELECT + " WHERE id = ?";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mencari periode evaluasi ID " + id, ex);
        }
    }

    public Optional<EvaluationPeriod> findActive() {
        String sql = BASE_SELECT + " WHERE is_active = 1 ORDER BY id DESC LIMIT 1";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mencari periode evaluasi aktif", ex);
        }
    }

    public Optional<EvaluationPeriod> findByCode(String periodCode) {
        String sql = BASE_SELECT + " WHERE period_code = ?";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, periodCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mencari periode evaluasi kode " + periodCode, ex);
        }
    }

    public EvaluationPeriod insert(EvaluationPeriod period) {
        String sql = "INSERT INTO evaluation_periods (period_code, title, start_date, end_date, is_active, calculated_at) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, period.getPeriodCode());
            ps.setString(2, period.getTitle());
            ps.setString(3, period.getStartDate().toString());
            ps.setString(4, period.getEndDate().toString());
            ps.setInt(5, period.isActive() ? 1 : 0);
            ps.setString(6, period.getCalculatedAt() != null ? period.getCalculatedAt().toString() : null);
            ps.executeUpdate();
            period.setId(queryLastInsertRowId(conn));
            return period;
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal menambahkan periode '" + period.getPeriodCode() + "'", ex);
        }
    }

    public void update(EvaluationPeriod period) {
        String sql = "UPDATE evaluation_periods SET period_code = ?, title = ?, start_date = ?, end_date = ? WHERE id = ?";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, period.getPeriodCode());
            ps.setString(2, period.getTitle());
            ps.setString(3, period.getStartDate().toString());
            ps.setString(4, period.getEndDate().toString());
            ps.setLong(5, period.getId());
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException("Periode dengan ID " + period.getId() + " tidak ditemukan");
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal memperbarui periode ID " + period.getId(), ex);
        }
    }

    public void setActivePeriod(long periodId) {
        dbManager.executeInTransaction(conn -> {
            setActivePeriod(conn, periodId);
            return null;
        });
    }

    public void setActivePeriod(Connection conn, long periodId) throws SQLException {
        try (PreparedStatement clearStmt = conn.prepareStatement("UPDATE evaluation_periods SET is_active = 0");
             PreparedStatement activateStmt = conn.prepareStatement("UPDATE evaluation_periods SET is_active = 1 WHERE id = ?")) {
            clearStmt.executeUpdate();
            activateStmt.setLong(1, periodId);
            int affected = activateStmt.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException("Periode dengan ID " + periodId + " tidak ditemukan");
            }
        }
    }

    public void updateCalculatedAt(Connection conn, long periodId, Instant calculatedAt) throws SQLException {
        String sql = "UPDATE evaluation_periods SET calculated_at = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, calculatedAt != null ? calculatedAt.toString() : null);
            ps.setLong(2, periodId);
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException("Periode dengan ID " + periodId + " tidak ditemukan");
            }
        }
    }

    private long queryLastInsertRowId(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid()")) {
            if (rs.next()) {
                return rs.getLong(1);
            }
            throw new SQLException("Gagal mengambil last_insert_rowid() untuk evaluation_periods");
        }
    }

    private EvaluationPeriod mapRow(ResultSet rs) throws SQLException {
        EvaluationPeriod p = new EvaluationPeriod();
        p.setId(rs.getLong("id"));
        p.setPeriodCode(rs.getString("period_code"));
        p.setTitle(rs.getString("title"));
        p.setStartDate(LocalDate.parse(rs.getString("start_date")));
        p.setEndDate(LocalDate.parse(rs.getString("end_date")));
        p.setActive(rs.getInt("is_active") == 1);
        String calcAt = rs.getString("calculated_at");
        if (calcAt != null && !calcAt.isBlank()) {
            p.setCalculatedAt(Instant.parse(calcAt));
        }
        return p;
    }
}
