package com.grandwhiz.spk.repository;

import com.grandwhiz.spk.model.SawCalculationDetail;
import com.grandwhiz.spk.model.SawCalculationRun;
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
 * Repository JDBC untuk snapshot hasil perhitungan {@code saw_calculation_runs}
 * dan {@code saw_calculation_details}.
 */
public class CalculationRepository {

    private final DatabaseConfig dbConfig;

    public CalculationRepository(DatabaseConfig dbConfig) {
        this.dbConfig = Objects.requireNonNull(dbConfig, "DatabaseConfig tidak boleh null");
    }

    /**
     * Menyimpan eksekusi perhitungan SMART-SAW beserta seluruh detail unitnya dalam satu transaksi ACID.
     * Jika {@code finalizePeriod == true}, status periode otomatis dikunci menjadi FINAL.
     */
    public SawCalculationRun saveCalculationRun(
            long periodId,
            long executedByUserId,
            boolean official,
            String notes,
            List<SawCalculationDetail> details,
            boolean finalizePeriod) {
        return dbConfig.executeInTransaction(conn -> {
            String insertRunSql = "INSERT INTO saw_calculation_runs "
                    + "(period_id, executed_by, is_official, notes) VALUES (?, ?, ?, ?)";
            long runId;
            try (PreparedStatement ps = conn.prepareStatement(insertRunSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, periodId);
                ps.setLong(2, executedByUserId);
                ps.setInt(3, official ? 1 : 0);
                ps.setString(4, notes);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new DataAccessException("Gagal memperoleh ID run perhitungan SMART-SAW");
                    }
                    runId = keys.getLong(1);
                }
            }

            String insertDetailSql = "INSERT INTO saw_calculation_details "
                    + "(run_id, service_unit_id, unit_name_snapshot, respondent_count, "
                    + "avg_c1, avg_c2, avg_c3, avg_c4, avg_c5, "
                    + "norm_c1, norm_c2, norm_c3, norm_c4, norm_c5, "
                    + "preference_score, rank_position, quality_category, weakest_criteria_code) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement psDet = conn.prepareStatement(insertDetailSql)) {
                for (SawCalculationDetail d : details) {
                    psDet.setLong(1, runId);
                    psDet.setLong(2, d.serviceUnitId());
                    psDet.setString(3, d.unitNameSnapshot());
                    psDet.setInt(4, d.respondentCount());
                    psDet.setDouble(5, d.avgC1());
                    psDet.setDouble(6, d.avgC2());
                    psDet.setDouble(7, d.avgC3());
                    psDet.setDouble(8, d.avgC4());
                    psDet.setDouble(9, d.avgC5());
                    psDet.setDouble(10, d.normC1());
                    psDet.setDouble(11, d.normC2());
                    psDet.setDouble(12, d.normC3());
                    psDet.setDouble(13, d.normC4());
                    psDet.setDouble(14, d.normC5());
                    psDet.setDouble(15, d.preferenceScore());
                    psDet.setInt(16, d.rankPosition());
                    psDet.setString(17, d.qualityCategory());
                    psDet.setString(18, d.weakestCriteriaCode());
                    psDet.addBatch();
                }
                psDet.executeBatch();
            }

            if (finalizePeriod) {
                try (PreparedStatement psPeriod = conn.prepareStatement(
                        "UPDATE evaluation_periods SET status = 'FINAL' WHERE id = ?")) {
                    psPeriod.setLong(1, periodId);
                    psPeriod.executeUpdate();
                }
            }

            return findRunByIdOnConn(conn, runId)
                    .orElseThrow(() -> new DataAccessException("Run perhitungan gagal dimuat setelah simpan"));
        });
    }

    public Optional<SawCalculationRun> findLatestRunByPeriod(long periodId, boolean officialOnly) {
        String sql = "SELECT r.id, r.period_id, r.executed_by, u.full_name AS executed_by_name, "
                + "r.executed_at, r.is_official, r.notes "
                + "FROM saw_calculation_runs r "
                + "JOIN users u ON r.executed_by = u.id "
                + "WHERE r.period_id = ? "
                + (officialOnly ? "AND r.is_official = 1 " : "")
                + "ORDER BY r.is_official DESC, r.executed_at DESC, r.id DESC LIMIT 1";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, periodId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRun(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca run perhitungan periode ID " + periodId, ex);
        }
    }

    public List<SawCalculationDetail> findDetailsByRunId(long runId) {
        String sql = "SELECT d.id, d.run_id, d.service_unit_id, su.code AS unit_code, "
                + "d.unit_name_snapshot, d.respondent_count, "
                + "d.avg_c1, d.avg_c2, d.avg_c3, d.avg_c4, d.avg_c5, "
                + "d.norm_c1, d.norm_c2, d.norm_c3, d.norm_c4, d.norm_c5, "
                + "d.preference_score, d.rank_position, d.quality_category, d.weakest_criteria_code "
                + "FROM saw_calculation_details d "
                + "JOIN service_units su ON d.service_unit_id = su.id "
                + "WHERE d.run_id = ? ORDER BY d.rank_position ASC, su.code ASC";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, runId);
            try (ResultSet rs = ps.executeQuery()) {
                List<SawCalculationDetail> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new SawCalculationDetail(
                            rs.getLong("id"),
                            rs.getLong("run_id"),
                            rs.getLong("service_unit_id"),
                            rs.getString("unit_code"),
                            rs.getString("unit_name_snapshot"),
                            rs.getInt("respondent_count"),
                            rs.getDouble("avg_c1"),
                            rs.getDouble("avg_c2"),
                            rs.getDouble("avg_c3"),
                            rs.getDouble("avg_c4"),
                            rs.getDouble("avg_c5"),
                            rs.getDouble("norm_c1"),
                            rs.getDouble("norm_c2"),
                            rs.getDouble("norm_c3"),
                            rs.getDouble("norm_c4"),
                            rs.getDouble("norm_c5"),
                            rs.getDouble("preference_score"),
                            rs.getInt("rank_position"),
                            rs.getString("quality_category"),
                            rs.getString("weakest_criteria_code")));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca detail hasil perhitungan run ID " + runId, ex);
        }
    }

    private Optional<SawCalculationRun> findRunByIdOnConn(Connection conn, long runId) throws SQLException {
        String sql = "SELECT r.id, r.period_id, r.executed_by, u.full_name AS executed_by_name, "
                + "r.executed_at, r.is_official, r.notes "
                + "FROM saw_calculation_runs r JOIN users u ON r.executed_by = u.id WHERE r.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, runId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRun(rs)) : Optional.empty();
            }
        }
    }

    private SawCalculationRun mapRun(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("executed_at");
        return new SawCalculationRun(
                rs.getLong("id"),
                rs.getLong("period_id"),
                rs.getLong("executed_by"),
                rs.getString("executed_by_name"),
                ts != null ? ts.toInstant() : Instant.now(),
                rs.getInt("is_official") == 1,
                rs.getString("notes"));
    }
}
