package com.grandwhiz.spk.repository;

import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.PeriodStatus;
import com.grandwhiz.spk.model.PeriodWeight;
import com.grandwhiz.spk.model.ServqualCriterion;
import com.grandwhiz.spk.util.DataAccessException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Repository JDBC untuk {@code evaluation_periods} dan {@code period_weights}
 * dengan pewarisan bobot bawaan dari master kriteria aktif (EV-03).
 */
public class PeriodRepository {

    private static final String BASE_PERIOD_SELECT =
            "SELECT id, period_code, period_name, start_date, end_date, status, created_at FROM evaluation_periods";

    private final DatabaseConfig dbConfig;

    public PeriodRepository(DatabaseConfig dbConfig) {
        this.dbConfig = Objects.requireNonNull(dbConfig, "DatabaseConfig tidak boleh null");
    }

    public List<EvaluationPeriod> findAllPeriods() {
        String sql = BASE_PERIOD_SELECT + " ORDER BY start_date DESC, id DESC";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<EvaluationPeriod> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapPeriod(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca daftar periode evaluasi", ex);
        }
    }

    public List<EvaluationPeriod> findFinalPeriods() {
        String sql = BASE_PERIOD_SELECT + " WHERE status = 'FINAL' ORDER BY start_date DESC, id DESC";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<EvaluationPeriod> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapPeriod(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca daftar periode FINAL", ex);
        }
    }

    public int countFinalPeriods() {
        String sql = "SELECT COUNT(*) FROM evaluation_periods WHERE status = 'FINAL'";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal menghitung periode FINAL", ex);
        }
    }

    public Optional<EvaluationPeriod> findById(long periodId) {
        String sql = BASE_PERIOD_SELECT + " WHERE id = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, periodId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapPeriod(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mencari periode ID " + periodId, ex);
        }
    }

    public Optional<EvaluationPeriod> findByCode(String periodCode) {
        String sql = BASE_PERIOD_SELECT + " WHERE period_code = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, periodCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapPeriod(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mencari periode '" + periodCode + "'", ex);
        }
    }

    /**
     * Membuat periode baru dalam status DRAFT sekaligus mewarisi bobot bawaan
     * dari seluruh kriteria aktif pada tabel {@code servqual_criteria}.
     */
    public EvaluationPeriod insertPeriodWithDefaultWeights(
            String periodCode,
            String periodName,
            LocalDate startDate,
            LocalDate endDate) {
        return dbConfig.executeInTransaction(conn -> {
            String insertPeriodSql = "INSERT INTO evaluation_periods "
                    + "(period_code, period_name, start_date, end_date, status) VALUES (?, ?, ?, ?, 'DRAFT')";
            long periodId;
            try (PreparedStatement ps = conn.prepareStatement(insertPeriodSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, periodCode);
                ps.setString(2, periodName);
                ps.setDate(3, startDate != null ? Date.valueOf(startDate) : null);
                ps.setDate(4, endDate != null ? Date.valueOf(endDate) : null);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new DataAccessException("Gagal memperoleh ID periode baru");
                    }
                    periodId = keys.getLong(1);
                }
            }

            copyDefaultWeightsOnConn(conn, periodId);
            return findByIdOnConn(conn, periodId)
                    .orElseThrow(() -> new DataAccessException("Periode baru tidak ditemukan"));
        });
    }

    public List<PeriodWeight> resetPeriodWeightsToDefault(long periodId) {
        dbConfig.executeInTransaction(conn -> {
            copyDefaultWeightsOnConn(conn, periodId);
            return null;
        });
        return findWeightsByPeriodId(periodId);
    }

    public EvaluationPeriod updatePeriod(long periodId, String periodCode, String periodName, LocalDate startDate, LocalDate endDate) {
        String sql = "UPDATE evaluation_periods SET period_code = ?, period_name = ?, start_date = ?, end_date = ? WHERE id = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, periodCode);
            ps.setString(2, periodName);
            ps.setDate(3, startDate != null ? Date.valueOf(startDate) : null);
            ps.setDate(4, endDate != null ? Date.valueOf(endDate) : null);
            ps.setLong(5, periodId);
            ps.executeUpdate();
            return findById(periodId).orElseThrow(() -> new DataAccessException("Periode tidak ditemukan"));
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal memperbarui periode '" + periodCode + "': " + ex.getMessage(), ex);
        }
    }

    public List<PeriodWeight> findWeightsByPeriodId(long periodId) {
        return findWeightsByPeriodId(periodId, false);
    }

    public List<PeriodWeight> findWeightsByPeriodId(long periodId, boolean includeInactive) {
        String sql = "SELECT pw.id, pw.period_id, pw.criteria_id, sc.code AS criteria_code, "
                + "sc.name AS criteria_name, sc.attribute_type, pw.raw_weight, pw.normalized_weight "
                + "FROM period_weights pw "
                + "JOIN servqual_criteria sc ON pw.criteria_id = sc.id "
                + "WHERE pw.period_id = ?"
                + (includeInactive ? "" : " AND sc.is_active = 1")
                + " ORDER BY sc.sort_order ASC, sc.code ASC";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, periodId);
            try (ResultSet rs = ps.executeQuery()) {
                List<PeriodWeight> weights = new ArrayList<>();
                while (rs.next()) {
                    weights.add(new PeriodWeight(
                            rs.getLong("id"),
                            rs.getLong("period_id"),
                            rs.getLong("criteria_id"),
                            rs.getString("criteria_code"),
                            rs.getString("criteria_name"),
                            rs.getString("attribute_type"),
                            rs.getInt("raw_weight"),
                            rs.getDouble("normalized_weight")));
                }
                return weights;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca bobot SMART periode ID " + periodId, ex);
        }
    }

    public List<PeriodWeight> saveWeights(long periodId, List<PeriodWeight> weights) {
        dbConfig.executeInTransaction(conn -> {
            String upsertSql = "INSERT INTO period_weights (period_id, criteria_id, raw_weight, normalized_weight) "
                    + "VALUES (?, ?, ?, ?) "
                    + "ON DUPLICATE KEY UPDATE raw_weight = VALUES(raw_weight), "
                    + "normalized_weight = VALUES(normalized_weight)";
            try (PreparedStatement ps = conn.prepareStatement(upsertSql)) {
                for (PeriodWeight pw : weights) {
                    ps.setLong(1, periodId);
                    ps.setLong(2, pw.criteriaId());
                    ps.setInt(3, pw.rawWeight());
                    ps.setDouble(4, pw.normalizedWeight());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            return null;
        });
        return findWeightsByPeriodId(periodId);
    }

    public int countDistinctRespondentsByPeriod(long periodId) {
        String sql = "SELECT COUNT(*) FROM survey_respondents WHERE period_id = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, periodId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal menghitung responden periode ID " + periodId, ex);
        }
    }

    private void copyDefaultWeightsOnConn(Connection conn, long periodId) throws SQLException {
        List<ServqualCriterion> activeCriteria = new ArrayList<>();
        String sqlCrit = "SELECT id, code, name, attribute_type, default_weight, is_active, sort_order, description "
                + "FROM servqual_criteria WHERE is_active = 1 ORDER BY sort_order ASC, code ASC";
        try (PreparedStatement ps = conn.prepareStatement(sqlCrit);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                activeCriteria.add(new ServqualCriterion(
                        rs.getLong("id"),
                        rs.getString("code"),
                        rs.getString("name"),
                        rs.getString("attribute_type"),
                        rs.getInt("default_weight"),
                        rs.getInt("is_active") == 1,
                        rs.getInt("sort_order"),
                        rs.getString("description")));
            }
        }
        if (activeCriteria.isEmpty()) {
            return;
        }
        try (PreparedStatement psDel = conn.prepareStatement("DELETE FROM period_weights WHERE period_id = ?")) {
            psDel.setLong(1, periodId);
            psDel.executeUpdate();
        }
        long sumRaw = activeCriteria.stream().mapToLong(ServqualCriterion::defaultWeight).sum();
        String insertSql = "INSERT INTO period_weights (period_id, criteria_id, raw_weight, normalized_weight) VALUES (?, ?, ?, ?)";
        try (PreparedStatement psIns = conn.prepareStatement(insertSql)) {
            for (ServqualCriterion c : activeCriteria) {
                double norm = sumRaw > 0 ? ((double) c.defaultWeight() / (double) sumRaw) : (1.0 / activeCriteria.size());
                psIns.setLong(1, periodId);
                psIns.setLong(2, c.id());
                psIns.setInt(3, c.defaultWeight());
                psIns.setDouble(4, norm);
                psIns.addBatch();
            }
            psIns.executeBatch();
        }
    }

    private Optional<EvaluationPeriod> findByIdOnConn(Connection conn, long periodId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(BASE_PERIOD_SELECT + " WHERE id = ?")) {
            ps.setLong(1, periodId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapPeriod(rs)) : Optional.empty();
            }
        }
    }

    private EvaluationPeriod mapPeriod(ResultSet rs) throws SQLException {
        Date sd = rs.getDate("start_date");
        Date ed = rs.getDate("end_date");
        Timestamp ts = rs.getTimestamp("created_at");
        return new EvaluationPeriod(
                rs.getLong("id"),
                rs.getString("period_code"),
                rs.getString("period_name"),
                sd != null ? sd.toLocalDate() : null,
                ed != null ? ed.toLocalDate() : null,
                PeriodStatus.fromCode(rs.getString("status")),
                ts != null ? ts.toInstant() : Instant.now());
    }
}
