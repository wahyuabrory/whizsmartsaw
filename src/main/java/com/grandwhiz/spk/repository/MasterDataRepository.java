package com.grandwhiz.spk.repository;

import com.grandwhiz.spk.model.QuestionnaireItemView;
import com.grandwhiz.spk.model.ServiceUnit;
import com.grandwhiz.spk.model.ServqualCriterion;
import com.grandwhiz.spk.util.DataAccessException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Repository JDBC untuk master unit pelayanan ({@code service_units}),
 * kriteria fleksibel ({@code servqual_criteria} V3), dan uraian aspek kuesioner ({@code questionnaire_items}).
 */
public class MasterDataRepository {

    private static final String BASE_CRITERIA_SELECT =
            "SELECT id, code, name, attribute_type, default_weight, is_active, sort_order, description "
                    + "FROM servqual_criteria ";

    private final DatabaseConfig dbConfig;

    public MasterDataRepository(DatabaseConfig dbConfig) {
        this.dbConfig = Objects.requireNonNull(dbConfig, "DatabaseConfig tidak boleh null");
    }

    // ==================== SERVICE UNITS ====================

    public List<ServiceUnit> findAllUnits() {
        String sql = "SELECT id, code, name, description, is_active, sort_order "
                + "FROM service_units ORDER BY sort_order ASC, code ASC";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<ServiceUnit> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapUnit(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca daftar unit pelayanan", ex);
        }
    }

    public List<ServiceUnit> findActiveUnits() {
        String sql = "SELECT id, code, name, description, is_active, sort_order "
                + "FROM service_units WHERE is_active = 1 ORDER BY sort_order ASC, code ASC";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<ServiceUnit> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapUnit(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca daftar unit aktif", ex);
        }
    }

    public Optional<ServiceUnit> findUnitById(long id) {
        String sql = "SELECT id, code, name, description, is_active, sort_order FROM service_units WHERE id = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapUnit(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mencari unit ID " + id, ex);
        }
    }

    public Optional<ServiceUnit> findUnitByCode(String code) {
        String sql = "SELECT id, code, name, description, is_active, sort_order FROM service_units WHERE code = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapUnit(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mencari unit kode " + code, ex);
        }
    }

    public ServiceUnit insertUnitWithDefaultItems(String code, String name, String description, int sortOrder) {
        return dbConfig.executeInTransaction(conn -> {
            String insertUnitSql = "INSERT INTO service_units (code, name, description, is_active, sort_order) "
                    + "VALUES (?, ?, ?, 1, ?)";
            long unitId;
            try (PreparedStatement ps = conn.prepareStatement(insertUnitSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, code);
                ps.setString(2, name);
                ps.setString(3, description);
                ps.setInt(4, sortOrder);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new DataAccessException("Gagal memperoleh ID unit baru");
                    }
                    unitId = keys.getLong(1);
                }
            }

            List<ServqualCriterion> criteria = findAllCriteriaOnConn(conn);
            int nextNum = findNextItemNumberOnConn(conn);
            String insertItemSql = "INSERT INTO questionnaire_items "
                    + "(service_unit_id, criteria_id, item_code, aspect_statement, is_active) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement psItem = conn.prepareStatement(insertItemSql)) {
                for (ServqualCriterion criterion : criteria) {
                    String itemCode = String.format("P%02d", nextNum++);
                    String defaultStatement = "Tingkat kepuasan tamu pada kriteria " + criterion.name()
                            + " untuk " + name + ".";
                    psItem.setLong(1, unitId);
                    psItem.setLong(2, criterion.id());
                    psItem.setString(3, itemCode);
                    psItem.setString(4, defaultStatement);
                    psItem.setInt(5, criterion.active() ? 1 : 0);
                    psItem.addBatch();
                }
                psItem.executeBatch();
            }
            return new ServiceUnit(unitId, code, name, description, true, sortOrder);
        });
    }

    public ServiceUnit updateUnit(long unitId, String code, String name, String description, int sortOrder) {
        String sql = "UPDATE service_units SET code = ?, name = ?, description = ?, sort_order = ? WHERE id = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            ps.setString(2, name);
            ps.setString(3, description);
            ps.setInt(4, sortOrder);
            ps.setLong(5, unitId);
            ps.executeUpdate();
            return findUnitById(unitId).orElseThrow(() -> new DataAccessException("Unit tidak ditemukan"));
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal memperbarui unit '" + code + "': " + ex.getMessage(), ex);
        }
    }

    public void setUnitActive(long unitId, boolean active) {
        dbConfig.executeInTransaction(conn -> {
            try (PreparedStatement psUnit = conn.prepareStatement(
                    "UPDATE service_units SET is_active = ? WHERE id = ?")) {
                psUnit.setInt(1, active ? 1 : 0);
                psUnit.setLong(2, unitId);
                psUnit.executeUpdate();
            }
            String syncItemSql = "UPDATE questionnaire_items qi "
                    + "JOIN servqual_criteria sc ON qi.criteria_id = sc.id "
                    + "SET qi.is_active = CASE WHEN ? = 1 AND sc.is_active = 1 THEN 1 ELSE 0 END "
                    + "WHERE qi.service_unit_id = ?";
            try (PreparedStatement psItem = conn.prepareStatement(syncItemSql)) {
                psItem.setInt(1, active ? 1 : 0);
                psItem.setLong(2, unitId);
                psItem.executeUpdate();
            }
            return null;
        });
    }

    public boolean isUnitReferencedInFinalSnapshot(long unitId) {
        String sql = "SELECT COUNT(*) FROM saw_calculation_details d "
                + "JOIN saw_calculation_runs r ON d.run_id = r.id "
                + "JOIN evaluation_periods p ON r.period_id = p.id "
                + "WHERE d.service_unit_id = ? AND p.status = 'FINAL'";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, unitId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal memeriksa riwayat snapshot unit ID " + unitId, ex);
        }
    }

    // ==================== FLEXIBLE CRITERIA (V3) ====================

    public List<ServqualCriterion> findAllCriteria() {
        try (Connection conn = dbConfig.openConnection()) {
            return findAllCriteriaOnConn(conn);
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca daftar kriteria penilaian", ex);
        }
    }

    public List<ServqualCriterion> findActiveCriteria() {
        try (Connection conn = dbConfig.openConnection()) {
            return findActiveCriteriaOnConn(conn);
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca daftar kriteria aktif", ex);
        }
    }

    public Optional<ServqualCriterion> findCriterionById(long criterionId) {
        String sql = BASE_CRITERIA_SELECT + "WHERE id = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, criterionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapCriterion(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mencari kriteria ID " + criterionId, ex);
        }
    }

    public Optional<ServqualCriterion> findCriterionByCode(String code) {
        String sql = BASE_CRITERIA_SELECT + "WHERE code = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapCriterion(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal mencari kriteria kode " + code, ex);
        }
    }

    public int countActiveCriteria() {
        String sql = "SELECT COUNT(*) FROM servqual_criteria WHERE is_active = 1";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal menghitung jumlah kriteria aktif", ex);
        }
    }

    /**
     * Menambahkan kriteria baru, menginisialisasi aspek kuesioner untuk seluruh unit eksisting,
     * serta menyinkronkan bobot default kriteria baru pada seluruh periode berstatus DRAFT.
     */
    public ServqualCriterion saveCriterion(
            String code,
            String name,
            String attributeType,
            int defaultWeight,
            int sortOrder,
            String description) {
        return dbConfig.executeInTransaction(conn -> {
            String insertSql = "INSERT INTO servqual_criteria "
                    + "(code, name, attribute_type, default_weight, is_active, sort_order, description) "
                    + "VALUES (?, ?, ?, ?, 1, ?, ?)";
            long critId;
            try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, code);
                ps.setString(2, name);
                ps.setString(3, attributeType);
                ps.setInt(4, defaultWeight);
                ps.setInt(5, sortOrder);
                ps.setString(6, description);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new DataAccessException("Gagal memperoleh ID kriteria baru");
                    }
                    critId = keys.getLong(1);
                }
            }

            List<ServiceUnit> allUnits = findAllUnitsOnConn(conn);
            int nextNum = findNextItemNumberOnConn(conn);
            String insertItemSql = "INSERT INTO questionnaire_items "
                    + "(service_unit_id, criteria_id, item_code, aspect_statement, is_active) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement psItem = conn.prepareStatement(insertItemSql)) {
                for (ServiceUnit unit : allUnits) {
                    String itemCode = String.format("P%02d", nextNum++);
                    String stmt = "Penilaian tamu terhadap kriteria " + name + " pada " + unit.name() + ".";
                    psItem.setLong(1, unit.id());
                    psItem.setLong(2, critId);
                    psItem.setString(3, itemCode);
                    psItem.setString(4, stmt);
                    psItem.setInt(5, unit.active() ? 1 : 0);
                    psItem.addBatch();
                }
                psItem.executeBatch();
            }

            syncDraftCriteriaItemsAndWeightsOnConn(conn);
            return findCriterionByIdOnConn(conn, critId)
                    .orElseThrow(() -> new DataAccessException("Kriteria baru gagal dimuat"));
        });
    }

    public ServqualCriterion updateCriterion(
            long criterionId,
            String code,
            String name,
            String attributeType,
            int defaultWeight,
            int sortOrder,
            String description) {
        String sql = "UPDATE servqual_criteria SET code = ?, name = ?, attribute_type = ?, "
                + "default_weight = ?, sort_order = ?, description = ? WHERE id = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            ps.setString(2, name);
            ps.setString(3, attributeType);
            ps.setInt(4, defaultWeight);
            ps.setInt(5, sortOrder);
            ps.setString(6, description);
            ps.setLong(7, criterionId);
            ps.executeUpdate();
            return findCriterionById(criterionId)
                    .orElseThrow(() -> new DataAccessException("Kriteria tidak ditemukan"));
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal memperbarui kriteria '" + code + "': " + ex.getMessage(), ex);
        }
    }

    public void setCriterionActive(long criterionId, boolean active) {
        dbConfig.executeInTransaction(conn -> {
            try (PreparedStatement psCrit = conn.prepareStatement(
                    "UPDATE servqual_criteria SET is_active = ? WHERE id = ?")) {
                psCrit.setInt(1, active ? 1 : 0);
                psCrit.setLong(2, criterionId);
                psCrit.executeUpdate();
            }
            if (active) {
                ensureQuestionnaireItemsExistOnConn(conn, criterionId);
            }
            String syncItems = "UPDATE questionnaire_items qi "
                    + "JOIN service_units su ON qi.service_unit_id = su.id "
                    + "SET qi.is_active = CASE WHEN ? = 1 AND su.is_active = 1 THEN 1 ELSE 0 END "
                    + "WHERE qi.criteria_id = ?";
            try (PreparedStatement psItem = conn.prepareStatement(syncItems)) {
                psItem.setInt(1, active ? 1 : 0);
                psItem.setLong(2, criterionId);
                psItem.executeUpdate();
            }
            syncDraftCriteriaItemsAndWeightsOnConn(conn);
            return null;
        });
    }

    public boolean isCriterionReferencedInFinalSnapshot(long criterionId) {
        String sql = "SELECT COUNT(*) FROM saw_calculation_criterion_values cv "
                + "JOIN saw_calculation_details d ON cv.detail_id = d.id "
                + "JOIN saw_calculation_runs r ON d.run_id = r.id "
                + "JOIN evaluation_periods p ON r.period_id = p.id "
                + "WHERE cv.criteria_id = ? AND p.status = 'FINAL'";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, criterionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal memeriksa riwayat kriteria ID " + criterionId, ex);
        }
    }

    public void syncDraftCriteriaItemsAndWeights() {
        dbConfig.executeInTransaction(conn -> {
            syncDraftCriteriaItemsAndWeightsOnConn(conn);
            return null;
        });
    }

    private void syncDraftCriteriaItemsAndWeightsOnConn(Connection conn) throws SQLException {
        List<ServqualCriterion> activeCriteria = findActiveCriteriaOnConn(conn);
        if (activeCriteria.isEmpty()) {
            return;
        }
        List<Long> draftPeriodIds = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM evaluation_periods WHERE status = 'DRAFT'");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                draftPeriodIds.add(rs.getLong(1));
            }
        }

        for (long periodId : draftPeriodIds) {
            // Hapus bobot pada periode DRAFT untuk kriteria yang dinonaktifkan (periode FINAL tidak tersentuh)
            try (PreparedStatement psDel = conn.prepareStatement(
                    "DELETE pw FROM period_weights pw JOIN servqual_criteria sc ON pw.criteria_id = sc.id "
                            + "WHERE pw.period_id = ? AND sc.is_active = 0")) {
                psDel.setLong(1, periodId);
                psDel.executeUpdate();
            }

            Map<Long, Integer> rawMap = new LinkedHashMap<>();
            try (PreparedStatement psRead = conn.prepareStatement(
                    "SELECT criteria_id, raw_weight FROM period_weights WHERE period_id = ?")) {
                psRead.setLong(1, periodId);
                try (ResultSet rs = psRead.executeQuery()) {
                    while (rs.next()) {
                        rawMap.put(rs.getLong("criteria_id"), rs.getInt("raw_weight"));
                    }
                }
            }

            long sumRaw = 0L;
            for (ServqualCriterion c : activeCriteria) {
                int w = rawMap.getOrDefault(c.id(), c.defaultWeight());
                rawMap.put(c.id(), w);
                sumRaw += w;
            }

            String upsertSql = "INSERT INTO period_weights (period_id, criteria_id, raw_weight, normalized_weight) "
                    + "VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE raw_weight = VALUES(raw_weight), "
                    + "normalized_weight = VALUES(normalized_weight)";
            try (PreparedStatement psUp = conn.prepareStatement(upsertSql)) {
                for (ServqualCriterion c : activeCriteria) {
                    int rw = rawMap.get(c.id());
                    double nw = sumRaw > 0 ? ((double) rw / (double) sumRaw) : (1.0 / activeCriteria.size());
                    psUp.setLong(1, periodId);
                    psUp.setLong(2, c.id());
                    psUp.setInt(3, rw);
                    psUp.setDouble(4, nw);
                    psUp.addBatch();
                }
                psUp.executeBatch();
            }
        }
    }

    private void ensureQuestionnaireItemsExistOnConn(Connection conn, long criterionId) throws SQLException {
        ServqualCriterion crit = findCriterionByIdOnConn(conn, criterionId).orElse(null);
        if (crit == null) {
            return;
        }
        String missingSql = "SELECT su.id, su.name, su.is_active FROM service_units su "
                + "WHERE NOT EXISTS (SELECT 1 FROM questionnaire_items qi "
                + "WHERE qi.service_unit_id = su.id AND qi.criteria_id = ?)";
        List<ServiceUnit> missingUnits = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(missingSql)) {
            ps.setLong(1, criterionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    missingUnits.add(new ServiceUnit(
                            rs.getLong("id"), "", rs.getString("name"), "", rs.getInt("is_active") == 1, 1));
                }
            }
        }
        if (missingUnits.isEmpty()) {
            return;
        }
        int nextNum = findNextItemNumberOnConn(conn);
        String insertItemSql = "INSERT INTO questionnaire_items "
                + "(service_unit_id, criteria_id, item_code, aspect_statement, is_active) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement psItem = conn.prepareStatement(insertItemSql)) {
            for (ServiceUnit u : missingUnits) {
                String itemCode = String.format("P%02d", nextNum++);
                psItem.setLong(1, u.id());
                psItem.setLong(2, criterionId);
                psItem.setString(3, itemCode);
                psItem.setString(4, "Penilaian tamu terhadap kriteria " + crit.name() + " pada " + u.name() + ".");
                psItem.setInt(5, u.active() ? 1 : 0);
                psItem.addBatch();
            }
            psItem.executeBatch();
        }
    }

    // ==================== QUESTIONNAIRE ITEMS ====================

    public List<QuestionnaireItemView> findAllQuestionnaireItemViews(Long filterUnitId) {
        StringBuilder sql = new StringBuilder(
                "SELECT qi.id, qi.service_unit_id, su.code AS unit_code, su.name AS unit_name, "
                        + "qi.criteria_id, sc.code AS criteria_code, sc.name AS criteria_name, "
                        + "qi.item_code, qi.aspect_statement, qi.is_active "
                        + "FROM questionnaire_items qi "
                        + "JOIN service_units su ON qi.service_unit_id = su.id "
                        + "JOIN servqual_criteria sc ON qi.criteria_id = sc.id ");
        if (filterUnitId != null && filterUnitId > 0) {
            sql.append("WHERE qi.service_unit_id = ? ");
        }
        sql.append("ORDER BY su.sort_order ASC, sc.sort_order ASC, sc.code ASC");

        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (filterUnitId != null && filterUnitId > 0) {
                ps.setLong(1, filterUnitId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<QuestionnaireItemView> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new QuestionnaireItemView(
                            rs.getLong("id"),
                            rs.getLong("service_unit_id"),
                            rs.getString("unit_code"),
                            rs.getString("unit_name"),
                            rs.getLong("criteria_id"),
                            rs.getString("criteria_code"),
                            rs.getString("criteria_name"),
                            rs.getString("item_code"),
                            rs.getString("aspect_statement"),
                            rs.getInt("is_active") == 1));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca daftar butir aspek kuesioner", ex);
        }
    }

    public void updateQuestionnaireItemStatement(long itemId, String aspectStatement) {
        String sql = "UPDATE questionnaire_items SET aspect_statement = ? WHERE id = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, aspectStatement);
            ps.setLong(2, itemId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal memperbarui uraian aspek kuesioner ID " + itemId, ex);
        }
    }

    private List<ServiceUnit> findAllUnitsOnConn(Connection conn) throws SQLException {
        String sql = "SELECT id, code, name, description, is_active, sort_order FROM service_units ORDER BY sort_order ASC, code ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<ServiceUnit> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapUnit(rs));
            }
            return list;
        }
    }

    private List<ServqualCriterion> findAllCriteriaOnConn(Connection conn) throws SQLException {
        String sql = BASE_CRITERIA_SELECT + "ORDER BY sort_order ASC, code ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<ServqualCriterion> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapCriterion(rs));
            }
            return list;
        }
    }

    private List<ServqualCriterion> findActiveCriteriaOnConn(Connection conn) throws SQLException {
        String sql = BASE_CRITERIA_SELECT + "WHERE is_active = 1 ORDER BY sort_order ASC, code ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<ServqualCriterion> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapCriterion(rs));
            }
            return list;
        }
    }

    private Optional<ServqualCriterion> findCriterionByIdOnConn(Connection conn, long id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(BASE_CRITERIA_SELECT + "WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapCriterion(rs)) : Optional.empty();
            }
        }
    }

    private int findNextItemNumberOnConn(Connection conn) throws SQLException {
        String sql = "SELECT item_code FROM questionnaire_items";
        int max = 0;
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String code = rs.getString(1);
                if (code != null && code.startsWith("P")) {
                    try {
                        int val = Integer.parseInt(code.substring(1));
                        if (val > max) {
                            max = val;
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        return max + 1;
    }

    private static ServqualCriterion mapCriterion(ResultSet rs) throws SQLException {
        return new ServqualCriterion(
                rs.getLong("id"),
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("attribute_type"),
                rs.getInt("default_weight"),
                rs.getInt("is_active") == 1,
                rs.getInt("sort_order"),
                rs.getString("description"));
    }

    private static ServiceUnit mapUnit(ResultSet rs) throws SQLException {
        return new ServiceUnit(
                rs.getLong("id"),
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("description"),
                rs.getInt("is_active") == 1,
                rs.getInt("sort_order"));
    }
}
