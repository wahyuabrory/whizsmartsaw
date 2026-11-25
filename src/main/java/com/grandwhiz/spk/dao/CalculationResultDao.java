package com.grandwhiz.spk.dao;

import com.grandwhiz.spk.config.DatabaseManager;
import com.grandwhiz.spk.model.CalculationResult;
import com.grandwhiz.spk.util.DataAccessException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * DAO akses tabel calculation_results (peringkat akhir & snapshot bobot SMART per periode).
 */
public class CalculationResultDao {

    private final DatabaseManager dbManager;

    public CalculationResultDao(DatabaseManager dbManager) {
        this.dbManager = Objects.requireNonNull(dbManager, "DatabaseManager tidak boleh null");
    }

    public List<CalculationResult> findByPeriodIdOrderedByRank(long periodId) {
        String sql = "SELECT id, period_id, alternative_id, preference_score, rank_position, status_label, "
                + "weakest_criterion_code, weakest_criterion_score, smart_weights_snapshot_json "
                + "FROM calculation_results WHERE period_id = ? ORDER BY rank_position ASC";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, periodId);
            try (ResultSet rs = ps.executeQuery()) {
                List<CalculationResult> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca hasil perhitungan untuk periode ID " + periodId, ex);
        }
    }

    public void replaceForPeriod(long periodId, List<CalculationResult> results) {
        dbManager.executeInTransaction(conn -> {
            replaceForPeriod(conn, periodId, results);
            return null;
        });
    }

    public void replaceForPeriod(Connection conn, long periodId, List<CalculationResult> results) throws SQLException {
        String deleteSql = "DELETE FROM calculation_results WHERE period_id = ?";
        try (PreparedStatement deletePs = conn.prepareStatement(deleteSql)) {
            deletePs.setLong(1, periodId);
            deletePs.executeUpdate();
        }

        String insertSql = "INSERT INTO calculation_results "
                + "(period_id, alternative_id, preference_score, rank_position, status_label, "
                + "weakest_criterion_code, weakest_criterion_score, smart_weights_snapshot_json) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement insertPs = conn.prepareStatement(insertSql)) {
            for (CalculationResult r : results) {
                insertPs.setLong(1, periodId);
                insertPs.setLong(2, r.getAlternativeId());
                insertPs.setDouble(3, r.getPreferenceScore());
                insertPs.setInt(4, r.getRankPosition());
                insertPs.setString(5, r.getStatusLabel());
                insertPs.setString(6, r.getWeakestCriterionCode());
                insertPs.setDouble(7, r.getWeakestCriterionScore());
                insertPs.setString(8, r.getSmartWeightsSnapshotJson());
                insertPs.addBatch();
            }
            insertPs.executeBatch();
        }
    }

    private CalculationResult mapRow(ResultSet rs) throws SQLException {
        CalculationResult r = new CalculationResult();
        r.setId(rs.getLong("id"));
        r.setPeriodId(rs.getLong("period_id"));
        r.setAlternativeId(rs.getLong("alternative_id"));
        r.setPreferenceScore(rs.getDouble("preference_score"));
        r.setRankPosition(rs.getInt("rank_position"));
        r.setStatusLabel(rs.getString("status_label"));
        r.setWeakestCriterionCode(rs.getString("weakest_criterion_code"));
        r.setWeakestCriterionScore(rs.getDouble("weakest_criterion_score"));
        r.setSmartWeightsSnapshotJson(rs.getString("smart_weights_snapshot_json"));
        return r;
    }
}
