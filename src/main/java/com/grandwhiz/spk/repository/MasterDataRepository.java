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
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Repository JDBC untuk master unit pelayanan ({@code service_units}),
 * lima dimensi SERVQUAL ({@code servqual_criteria}), dan uraian aspek kuesioner ({@code questionnaire_items}).
 */
public class MasterDataRepository {

    private final DatabaseConfig dbConfig;

    public MasterDataRepository(DatabaseConfig dbConfig) {
        this.dbConfig = Objects.requireNonNull(dbConfig, "DatabaseConfig tidak boleh null");
    }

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

    /**
     * Menambahkan unit pelayanan baru sekaligus menginisialisasi 5 butir aspek SERVQUAL (C1-C5).
     */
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
                    + "(service_unit_id, criteria_id, item_code, aspect_statement, is_active) VALUES (?, ?, ?, ?, 1)";
            try (PreparedStatement psItem = conn.prepareStatement(insertItemSql)) {
                for (ServqualCriterion criterion : criteria) {
                    String itemCode = String.format("P%02d", nextNum++);
                    String defaultStatement = "Tingkat kepuasan tamu pada dimensi " + criterion.name()
                            + " untuk " + name + ".";
                    psItem.setLong(1, unitId);
                    psItem.setLong(2, criterion.id());
                    psItem.setString(3, itemCode);
                    psItem.setString(4, defaultStatement);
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
            try (PreparedStatement psItem = conn.prepareStatement(
                    "UPDATE questionnaire_items SET is_active = ? WHERE service_unit_id = ?")) {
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

    public List<ServqualCriterion> findAllCriteria() {
        try (Connection conn = dbConfig.openConnection()) {
            return findAllCriteriaOnConn(conn);
        } catch (SQLException ex) {
            throw new DataAccessException("Gagal membaca daftar dimensi SERVQUAL", ex);
        }
    }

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
        sql.append("ORDER BY su.sort_order ASC, sc.code ASC");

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

    private List<ServqualCriterion> findAllCriteriaOnConn(Connection conn) throws SQLException {
        String sql = "SELECT id, code, name, attribute_type, description FROM servqual_criteria ORDER BY code ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<ServqualCriterion> list = new ArrayList<>();
            while (rs.next()) {
                list.add(new ServqualCriterion(
                        rs.getLong("id"),
                        rs.getString("code"),
                        rs.getString("name"),
                        rs.getString("attribute_type"),
                        rs.getString("description")));
            }
            return list;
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

    private ServiceUnit mapUnit(ResultSet rs) throws SQLException {
        return new ServiceUnit(
                rs.getLong("id"),
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("description"),
                rs.getInt("is_active") == 1,
                rs.getInt("sort_order"));
    }
}
