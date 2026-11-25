package com.grandwhiz.spk.dao;

import com.grandwhiz.spk.config.DatabaseManager;
import com.grandwhiz.spk.model.EvaluationScore;
import com.grandwhiz.spk.util.DataAccessException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * DAO akses tabel evaluation_scores (matriks skor persepsi per periode).
 */
public class EvaluationScoreDao {

    private final DatabaseManager dbManager;

    public EvaluationScoreDao(DatabaseManager dbManager) {
        this.dbManager = Objects.requireNonNull(dbManager, "DatabaseManager tidak boleh null");
    }

    public List<EvaluationScore> findByPeriodId(long periodId) {
        String sql = "SELECT id, period_id, alternative_id, criterion_id, score_value, respondent_count "
                + "FROM evaluation_scores WHERE period_id = ? ORDER BY alternative_id ASC, criterion_id ASC";
        try (Connection conn = dbManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, periodId);
            try (ResultSet rs = ps.executeQuery()) {
                List<EvaluationScore> scores = new ArrayList<>();
                while (rs.next()) {
                    scores.add(mapRow(rs));
                }
                return scores;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca skor evaluasi untuk periode ID " + periodId, ex);
        }
    }

    public void upsertBatch(long periodId, List<EvaluationScore> scores) {
        dbManager.executeInTransaction(conn -> {
            upsertBatch(conn, periodId, scores);
            return null;
        });
    }

    public void upsertBatch(Connection conn, long periodId, List<EvaluationScore> scores) throws SQLException {
        String sql = "INSERT INTO evaluation_scores (period_id, alternative_id, criterion_id, score_value, respondent_count) "
                + "VALUES (?, ?, ?, ?, ?) "
                + "ON CONFLICT(period_id, alternative_id, criterion_id) DO UPDATE SET "
                + "score_value = excluded.score_value, respondent_count = excluded.respondent_count";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (EvaluationScore score : scores) {
                ps.setLong(1, periodId);
                ps.setLong(2, score.getAlternativeId());
                ps.setLong(3, score.getCriterionId());
                ps.setDouble(4, score.getScoreValue());
                ps.setInt(5, score.getRespondentCount());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public void deleteByPeriodId(Connection conn, long periodId) throws SQLException {
        String sql = "DELETE FROM evaluation_scores WHERE period_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, periodId);
            ps.executeUpdate();
        }
    }

    private EvaluationScore mapRow(ResultSet rs) throws SQLException {
        EvaluationScore s = new EvaluationScore();
        s.setId(rs.getLong("id"));
        s.setPeriodId(rs.getLong("period_id"));
        s.setAlternativeId(rs.getLong("alternative_id"));
        s.setCriterionId(rs.getLong("criterion_id"));
        s.setScoreValue(rs.getDouble("score_value"));
        s.setRespondentCount(rs.getInt("respondent_count"));
        return s;
    }
}
