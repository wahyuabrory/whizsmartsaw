package com.grandwhiz.spk.repository;

import com.grandwhiz.spk.model.ImportRowEntry;
import com.grandwhiz.spk.model.ServqualCriterion;
import com.grandwhiz.spk.model.SourceType;
import com.grandwhiz.spk.model.SurveyRespondent;
import com.grandwhiz.spk.model.UnitCompletenessSummary;
import com.grandwhiz.spk.model.UnitRawAggregate;
import com.grandwhiz.spk.util.DataAccessException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Repository JDBC untuk responden anonim ({@code survey_respondents}) dan skor kuesioner ({@code survey_scores}).
 */
public class SurveyRepository {

    private final DatabaseConfig dbConfig;

    public SurveyRepository(DatabaseConfig dbConfig) {
        this.dbConfig = Objects.requireNonNull(dbConfig, "DatabaseConfig tidak boleh null");
    }

    public List<UnitCompletenessSummary> findUnitCompleteness(long periodId) {
        String sql = "SELECT su.id AS service_unit_id, su.code AS unit_code, su.name AS unit_name, "
                + "COUNT(DISTINCT sr.id) AS resp_count "
                + "FROM service_units su "
                + "LEFT JOIN survey_scores ss ON ss.service_unit_id = su.id "
                + "LEFT JOIN survey_respondents sr ON ss.respondent_id = sr.id AND sr.period_id = ? "
                + "WHERE su.is_active = 1 "
                + "GROUP BY su.id, su.code, su.name, su.sort_order "
                + "ORDER BY su.sort_order ASC, su.code ASC";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, periodId);
            try (ResultSet rs = ps.executeQuery()) {
                List<UnitCompletenessSummary> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new UnitCompletenessSummary(
                            rs.getLong("service_unit_id"),
                            rs.getString("unit_code"),
                            rs.getString("unit_name"),
                            rs.getInt("resp_count")));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca kelengkapan responden periode ID " + periodId, ex);
        }
    }

    /**
     * Menghitung agregasi rata-rata skor Xij pada presisi penuh (SUM/COUNT) langsung dari MySQL
     * untuk seluruh unit pelayanan aktif pada periode terkait.
     */
    public List<UnitRawAggregate> findAggregatedMatrix(long periodId) {
        String sql = "SELECT su.id AS service_unit_id, su.code AS unit_code, su.name AS unit_name, "
                + "COUNT(DISTINCT sr.id) AS resp_count, "
                + "SUM(CASE WHEN sc.code = 'C1' THEN ss.score ELSE 0 END) AS sum_c1, "
                + "SUM(CASE WHEN sc.code = 'C1' THEN 1 ELSE 0 END) AS cnt_c1, "
                + "SUM(CASE WHEN sc.code = 'C2' THEN ss.score ELSE 0 END) AS sum_c2, "
                + "SUM(CASE WHEN sc.code = 'C2' THEN 1 ELSE 0 END) AS cnt_c2, "
                + "SUM(CASE WHEN sc.code = 'C3' THEN ss.score ELSE 0 END) AS sum_c3, "
                + "SUM(CASE WHEN sc.code = 'C3' THEN 1 ELSE 0 END) AS cnt_c3, "
                + "SUM(CASE WHEN sc.code = 'C4' THEN ss.score ELSE 0 END) AS sum_c4, "
                + "SUM(CASE WHEN sc.code = 'C4' THEN 1 ELSE 0 END) AS cnt_c4, "
                + "SUM(CASE WHEN sc.code = 'C5' THEN ss.score ELSE 0 END) AS sum_c5, "
                + "SUM(CASE WHEN sc.code = 'C5' THEN 1 ELSE 0 END) AS cnt_c5 "
                + "FROM service_units su "
                + "JOIN survey_scores ss ON ss.service_unit_id = su.id "
                + "JOIN survey_respondents sr ON ss.respondent_id = sr.id AND sr.period_id = ? "
                + "JOIN servqual_criteria sc ON ss.criteria_id = sc.id "
                + "WHERE su.is_active = 1 "
                + "GROUP BY su.id, su.code, su.name, su.sort_order "
                + "ORDER BY su.sort_order ASC, su.code ASC";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, periodId);
            try (ResultSet rs = ps.executeQuery()) {
                List<UnitRawAggregate> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new UnitRawAggregate(
                            rs.getLong("service_unit_id"),
                            rs.getString("unit_code"),
                            rs.getString("unit_name"),
                            rs.getInt("resp_count"),
                            divideExact(rs.getLong("sum_c1"), rs.getLong("cnt_c1")),
                            divideExact(rs.getLong("sum_c2"), rs.getLong("cnt_c2")),
                            divideExact(rs.getLong("sum_c3"), rs.getLong("cnt_c3")),
                            divideExact(rs.getLong("sum_c4"), rs.getLong("cnt_c4")),
                            divideExact(rs.getLong("sum_c5"), rs.getLong("cnt_c5"))));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mengagregasi matriks skor survei periode ID " + periodId, ex);
        }
    }

    public List<SurveyRespondent> findRespondentsByPeriod(long periodId) {
        String sql = "SELECT id, period_id, respondent_code, submitted_at, source_type "
                + "FROM survey_respondents WHERE period_id = ? ORDER BY respondent_code ASC";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, periodId);
            try (ResultSet rs = ps.executeQuery()) {
                List<SurveyRespondent> list = new ArrayList<>();
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("submitted_at");
                    list.add(new SurveyRespondent(
                            rs.getLong("id"),
                            rs.getLong("period_id"),
                            rs.getString("respondent_code"),
                            ts != null ? ts.toInstant() : Instant.now(),
                            SourceType.fromCode(rs.getString("source_type"))));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca daftar responden periode ID " + periodId, ex);
        }
    }

    public void saveSingleRespondentScores(
            long periodId,
            String respondentCode,
            long serviceUnitId,
            SourceType sourceType,
            Map<Long, Integer> scoreByCriteriaId) {
        dbConfig.executeInTransaction(conn -> {
            String upsertRespSql = "INSERT INTO survey_respondents (period_id, respondent_code, source_type) "
                    + "VALUES (?, ?, ?) "
                    + "ON DUPLICATE KEY UPDATE source_type = VALUES(source_type), submitted_at = CURRENT_TIMESTAMP";
            try (PreparedStatement psResp = conn.prepareStatement(upsertRespSql)) {
                psResp.setLong(1, periodId);
                psResp.setString(2, respondentCode);
                psResp.setString(3, sourceType.getCode());
                psResp.executeUpdate();
            }

            long respondentId = findRespondentIdOnConn(conn, periodId, respondentCode);
            String upsertScoreSql = "INSERT INTO survey_scores (respondent_id, service_unit_id, criteria_id, score) "
                    + "VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE score = VALUES(score)";
            try (PreparedStatement psScore = conn.prepareStatement(upsertScoreSql)) {
                for (Map.Entry<Long, Integer> entry : scoreByCriteriaId.entrySet()) {
                    psScore.setLong(1, respondentId);
                    psScore.setLong(2, serviceUnitId);
                    psScore.setLong(3, entry.getKey());
                    psScore.setInt(4, entry.getValue());
                    psScore.addBatch();
                }
                psScore.executeBatch();
            }
            return null;
        });
    }

    /**
     * Menyimpan seluruh baris responden hasil impor (.csv/.xlsx) dalam satu transaksi ACID atomik.
     */
    public void saveImportedBatch(
            long periodId,
            SourceType sourceType,
            List<ImportRowEntry> validRows,
            Map<String, Long> unitIdByCode,
            List<ServqualCriterion> criteria) {
        if (validRows == null || validRows.isEmpty()) {
            return;
        }
        dbConfig.executeInTransaction(conn -> {
            Map<String, String> uniqueRespondents = new LinkedHashMap<>();
            for (ImportRowEntry row : validRows) {
                uniqueRespondents.put(row.respondentCode(), sourceType.getCode());
            }

            String upsertRespSql = "INSERT INTO survey_respondents (period_id, respondent_code, source_type) "
                    + "VALUES (?, ?, ?) "
                    + "ON DUPLICATE KEY UPDATE source_type = VALUES(source_type), submitted_at = CURRENT_TIMESTAMP";
            try (PreparedStatement psResp = conn.prepareStatement(upsertRespSql)) {
                for (String code : uniqueRespondents.keySet()) {
                    psResp.setLong(1, periodId);
                    psResp.setString(2, code);
                    psResp.setString(3, sourceType.getCode());
                    psResp.addBatch();
                }
                psResp.executeBatch();
            }

            Map<String, Long> respIdByCode = loadRespondentIdsOnConn(conn, periodId);
            String upsertScoreSql = "INSERT INTO survey_scores (respondent_id, service_unit_id, criteria_id, score) "
                    + "VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE score = VALUES(score)";
            try (PreparedStatement psScore = conn.prepareStatement(upsertScoreSql)) {
                int batchCounter = 0;
                for (ImportRowEntry row : validRows) {
                    Long respId = respIdByCode.get(row.respondentCode());
                    Long unitId = unitIdByCode.get(row.unitCode());
                    if (respId == null || unitId == null) {
                        throw new DataAccessException(
                                "Gagal memetakan responden/unit untuk " + row.respondentCode() + " / " + row.unitCode());
                    }
                    int[] scores = row.scoresArray();
                    for (int j = 0; j < criteria.size(); j++) {
                        psScore.setLong(1, respId);
                        psScore.setLong(2, unitId);
                        psScore.setLong(3, criteria.get(j).id());
                        psScore.setInt(4, scores[j]);
                        psScore.addBatch();
                        batchCounter++;
                    }
                    if (batchCounter >= 500) {
                        psScore.executeBatch();
                        batchCounter = 0;
                    }
                }
                if (batchCounter > 0) {
                    psScore.executeBatch();
                }
            }
            return null;
        });
    }

    public void clearScoresForPeriod(long periodId) {
        String sql = "DELETE FROM survey_respondents WHERE period_id = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, periodId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal menghapus data survei periode ID " + periodId, ex);
        }
    }

    private long findRespondentIdOnConn(Connection conn, long periodId, String respondentCode) throws SQLException {
        String sql = "SELECT id FROM survey_respondents WHERE period_id = ? AND respondent_code = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, periodId);
            ps.setString(2, respondentCode);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new DataAccessException("Responden '" + respondentCode + "' tidak ditemukan");
                }
                return rs.getLong(1);
            }
        }
    }

    private Map<String, Long> loadRespondentIdsOnConn(Connection conn, long periodId) throws SQLException {
        String sql = "SELECT id, respondent_code FROM survey_respondents WHERE period_id = ?";
        Map<String, Long> map = new HashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, periodId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getString("respondent_code"), rs.getLong("id"));
                }
            }
        }
        return map;
    }

    private static double divideExact(long sum, long count) {
        return count <= 0 ? 0.0 : (double) sum / (double) count;
    }
}
