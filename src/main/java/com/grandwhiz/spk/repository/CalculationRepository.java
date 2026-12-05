package com.grandwhiz.spk.repository;

import com.grandwhiz.spk.model.SawCalculationCriterionValue;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Repository JDBC untuk snapshot hasil perhitungan {@code saw_calculation_runs},
 * {@code saw_calculation_details}, dan {@code saw_calculation_criterion_values} (V3).
 */
public class CalculationRepository {

    private final DatabaseConfig dbConfig;

    public CalculationRepository(DatabaseConfig dbConfig) {
        this.dbConfig = Objects.requireNonNull(dbConfig, "DatabaseConfig tidak boleh null");
    }

    /**
     * Menyimpan eksekusi perhitungan SMART-SAW beserta seluruh detail unit dan nilai kriteria dinamis
     * dalam satu transaksi ACID. Jika {@code finalizePeriod == true}, status periode dikunci menjadi FINAL.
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
                    + "preference_score, rank_position, weakest_criteria_code) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            String insertCritValSql = "INSERT INTO saw_calculation_criterion_values "
                    + "(detail_id, criteria_id, criteria_code, criteria_name, attribute_type, "
                    + "raw_weight, normalized_weight, avg_score, norm_score) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

            try (PreparedStatement psDet = conn.prepareStatement(insertDetailSql, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement psVal = conn.prepareStatement(insertCritValSql)) {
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
                    psDet.setString(17, d.weakestCriteriaCode());
                    psDet.executeUpdate();

                    long detailId;
                    try (ResultSet dKeys = psDet.getGeneratedKeys()) {
                        if (!dKeys.next()) {
                            throw new DataAccessException("Gagal memperoleh ID detail perhitungan SAW");
                        }
                        detailId = dKeys.getLong(1);
                    }

                    for (SawCalculationCriterionValue cv : d.criterionValues()) {
                        psVal.setLong(1, detailId);
                        psVal.setLong(2, cv.criteriaId());
                        psVal.setString(3, cv.criteriaCode());
                        psVal.setString(4, cv.criteriaName());
                        psVal.setString(5, cv.attributeType());
                        psVal.setInt(6, cv.rawWeight());
                        psVal.setDouble(7, cv.normalizedWeight());
                        psVal.setDouble(8, cv.avgScore());
                        psVal.setDouble(9, cv.normScore());
                        psVal.addBatch();
                    }
                }
                psVal.executeBatch();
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
                + "d.preference_score, d.rank_position, d.weakest_criteria_code "
                + "FROM saw_calculation_details d "
                + "JOIN service_units su ON d.service_unit_id = su.id "
                + "WHERE d.run_id = ? ORDER BY d.rank_position ASC, su.code ASC";
        try (Connection conn = dbConfig.openConnection()) {
            Map<Long, List<SawCalculationCriterionValue>> critMap = findAllCriterionValuesByRunOnConn(conn, runId);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, runId);
                try (ResultSet rs = ps.executeQuery()) {
                    List<SawCalculationDetail> list = new ArrayList<>();
                    while (rs.next()) {
                        long detId = rs.getLong("id");
                        list.add(new SawCalculationDetail(
                                detId,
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
                                rs.getString("weakest_criteria_code"),
                                critMap.getOrDefault(detId, List.of())));
                    }
                    return list;
                }
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca detail hasil perhitungan run ID " + runId, ex);
        }
    }

    public List<SawCalculationCriterionValue> findCriterionValues(long detailId) {
        String sql = "SELECT id, detail_id, criteria_id, criteria_code, criteria_name, attribute_type, "
                + "raw_weight, normalized_weight, avg_score, norm_score "
                + "FROM saw_calculation_criterion_values WHERE detail_id = ? ORDER BY id ASC";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, detailId);
            try (ResultSet rs = ps.executeQuery()) {
                List<SawCalculationCriterionValue> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapCritVal(rs));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca nilai kriteria detail ID " + detailId, ex);
        }
    }

    public Map<Long, List<SawCalculationCriterionValue>> findAllCriterionValuesByRun(long runId) {
        try (Connection conn = dbConfig.openConnection()) {
            return findAllCriterionValuesByRunOnConn(conn, runId);
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca nilai kriteria run ID " + runId, ex);
        }
    }

    private Map<Long, List<SawCalculationCriterionValue>> findAllCriterionValuesByRunOnConn(
            Connection conn, long runId) throws SQLException {
        String sql = "SELECT cv.id, cv.detail_id, cv.criteria_id, cv.criteria_code, cv.criteria_name, "
                + "cv.attribute_type, cv.raw_weight, cv.normalized_weight, cv.avg_score, cv.norm_score "
                + "FROM saw_calculation_criterion_values cv "
                + "JOIN saw_calculation_details d ON cv.detail_id = d.id "
                + "WHERE d.run_id = ? ORDER BY cv.detail_id ASC, cv.id ASC";
        Map<Long, List<SawCalculationCriterionValue>> map = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, runId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SawCalculationCriterionValue cv = mapCritVal(rs);
                    map.computeIfAbsent(cv.detailId(), k -> new ArrayList<>()).add(cv);
                }
            }
        }
        return map;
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

    private static SawCalculationCriterionValue mapCritVal(ResultSet rs) throws SQLException {
        return new SawCalculationCriterionValue(
                rs.getLong("id"),
                rs.getLong("detail_id"),
                rs.getLong("criteria_id"),
                rs.getString("criteria_code"),
                rs.getString("criteria_name"),
                rs.getString("attribute_type"),
                rs.getInt("raw_weight"),
                rs.getDouble("normalized_weight"),
                rs.getDouble("avg_score"),
                rs.getDouble("norm_score"));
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
