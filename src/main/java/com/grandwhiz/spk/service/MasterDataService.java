package com.grandwhiz.spk.service;

import com.grandwhiz.spk.config.DatabaseManager;
import com.grandwhiz.spk.dao.CriterionDao;
import com.grandwhiz.spk.dao.ServiceAlternativeDao;
import com.grandwhiz.spk.model.Criterion;
import com.grandwhiz.spk.model.CriterionType;
import com.grandwhiz.spk.model.ServiceAlternative;
import com.grandwhiz.spk.model.SmartSawCalculationOutput.CriterionWeightRow;
import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.ValidationException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Layanan pengelolaan master data kriteria SERVQUAL (termasuk normalisasi bobot SMART)
 * dan alternatif unit pelayanan hotel.
 */
public class MasterDataService {

    public static final double MIN_RAW_WEIGHT = 1.0;
    public static final double MAX_RAW_WEIGHT = 100.0;

    private final DatabaseManager dbManager;
    private final CriterionDao criterionDao;
    private final ServiceAlternativeDao alternativeDao;
    private final SmartSawCalculatorService calculatorService;

    public MasterDataService(
            DatabaseManager dbManager,
            CriterionDao criterionDao,
            ServiceAlternativeDao alternativeDao,
            SmartSawCalculatorService calculatorService) {
        this.dbManager = Objects.requireNonNull(dbManager, "DatabaseManager tidak boleh null");
        this.criterionDao = Objects.requireNonNull(criterionDao, "CriterionDao tidak boleh null");
        this.alternativeDao = Objects.requireNonNull(alternativeDao, "ServiceAlternativeDao tidak boleh null");
        this.calculatorService = Objects.requireNonNull(calculatorService, "SmartSawCalculatorService tidak boleh null");
    }

    public List<Criterion> listAllCriteria() {
        return criterionDao.findAll();
    }

    public List<Criterion> listActiveCriteria() {
        return criterionDao.findAllActive();
    }

    public Criterion createCriterion(
            String code, String name, String description, CriterionType type, double rawWeight) {
        AuthorizationGuard.requireAdmin();

        String cleanCode = validateCode(code, "Kode kriteria");
        String cleanName = validateRequiredText(name, "Nama kriteria");
        if (type == null) {
            throw new ValidationException("Tipe kriteria (BENEFIT/COST) wajib dipilih.");
        }
        validateRawWeight(cleanCode, rawWeight);

        if (criterionDao.findByCode(cleanCode).isPresent()) {
            throw new ValidationException("Kode kriteria '" + cleanCode + "' sudah ada.");
        }

        Criterion created = dbManager.executeInTransaction(conn -> {
            Criterion c = new Criterion();
            c.setCode(cleanCode);
            c.setName(cleanName);
            c.setDescription(description != null ? description.trim() : "");
            c.setType(type);
            c.setRawWeight(rawWeight);
            c.setNormalizedWeight(1.0);
            c.setActive(true);
            Criterion inserted = criterionDao.insert(conn, c);
            rebalanceActiveCriterionWeights(conn);
            return inserted;
        });

        AppEventBus.publish(EventType.CRITERIA_UPDATED);
        return criterionDao.findById(created.getId()).orElse(created);
    }

    public List<Criterion> updateCriteriaWeightsAndTypes(List<Criterion> updatedCriteria) {
        AuthorizationGuard.requireAdmin();
        if (updatedCriteria == null || updatedCriteria.isEmpty()) {
            throw new ValidationException("Daftar kriteria yang diperbarui tidak boleh kosong.");
        }

        for (Criterion c : updatedCriteria) {
            if (c.getType() == null) {
                throw new ValidationException("Tipe kriteria " + c.getCode() + " wajib dipilih.");
            }
            validateRequiredText(c.getName(), "Nama kriteria " + c.getCode());
            validateRawWeight(c.getCode(), c.getRawWeight());
        }

        dbManager.executeInTransaction(conn -> {
            for (Criterion c : updatedCriteria) {
                criterionDao.update(conn, c);
            }
            rebalanceActiveCriterionWeights(conn);
            return null;
        });

        AppEventBus.publish(EventType.CRITERIA_UPDATED);
        return criterionDao.findAllActive();
    }

    public void setCriterionActive(long criterionId, boolean active) {
        AuthorizationGuard.requireAdmin();

        Criterion target = criterionDao.findById(criterionId)
                .orElseThrow(() -> new ValidationException("Kriteria tidak ditemukan."));

        if (!active && target.isActive()) {
            long activeCount = criterionDao.findAllActive().size();
            if (activeCount <= 1) {
                throw new ValidationException("Minimal 1 kriteria SERVQUAL harus tetap aktif.");
            }
        }

        dbManager.executeInTransaction(conn -> {
            criterionDao.setActive(conn, criterionId, active);
            rebalanceActiveCriterionWeights(conn);
            return null;
        });

        AppEventBus.publish(EventType.CRITERIA_UPDATED);
    }

    public List<ServiceAlternative> listAllAlternatives() {
        return alternativeDao.findAll();
    }

    public List<ServiceAlternative> listActiveAlternatives() {
        return alternativeDao.findAllActive();
    }

    public ServiceAlternative createAlternative(String code, String name, String description) {
        AuthorizationGuard.requireAdmin();

        String cleanCode = validateCode(code, "Kode alternatif");
        String cleanName = validateRequiredText(name, "Nama layanan");
        if (alternativeDao.findByCode(cleanCode).isPresent()) {
            throw new ValidationException("Kode alternatif '" + cleanCode + "' sudah ada.");
        }

        ServiceAlternative alt = new ServiceAlternative();
        alt.setCode(cleanCode);
        alt.setName(cleanName);
        alt.setDescription(description != null ? description.trim() : "");
        alt.setActive(true);

        ServiceAlternative inserted = alternativeDao.insert(alt);
        AppEventBus.publish(EventType.ALTERNATIVES_UPDATED);
        return inserted;
    }

    public void updateAlternative(long id, String code, String name, String description) {
        AuthorizationGuard.requireAdmin();

        String cleanCode = validateCode(code, "Kode alternatif");
        String cleanName = validateRequiredText(name, "Nama layanan");

        ServiceAlternative existing = alternativeDao.findById(id)
                .orElseThrow(() -> new ValidationException("Alternatif layanan tidak ditemukan."));

        alternativeDao.findByCode(cleanCode).ifPresent(other -> {
            if (other.getId() != id) {
                throw new ValidationException("Kode alternatif '" + cleanCode + "' sudah dipakai layanan lain.");
            }
        });

        existing.setCode(cleanCode);
        existing.setName(cleanName);
        existing.setDescription(description != null ? description.trim() : "");
        alternativeDao.update(existing);
        AppEventBus.publish(EventType.ALTERNATIVES_UPDATED);
    }

    public void setAlternativeActive(long id, boolean active) {
        AuthorizationGuard.requireAdmin();

        ServiceAlternative existing = alternativeDao.findById(id)
                .orElseThrow(() -> new ValidationException("Alternatif layanan tidak ditemukan."));

        if (!active && existing.isActive()) {
            long activeCount = alternativeDao.findAllActive().size();
            if (activeCount <= 2) {
                throw new ValidationException("Minimal 2 alternatif layanan harus tetap aktif untuk pemeringkatan.");
            }
        }

        alternativeDao.setActive(id, active);
        AppEventBus.publish(EventType.ALTERNATIVES_UPDATED);
    }

    private void rebalanceActiveCriterionWeights(Connection conn) throws SQLException {
        List<Criterion> activeCriteria = findAllActiveOnConnection(conn);
        if (activeCriteria.isEmpty()) {
            throw new ValidationException("Minimal 1 kriteria aktif wajib tersedia.");
        }
        List<CriterionWeightRow> normalized = calculatorService.normalizeSmartWeights(activeCriteria);
        List<Criterion> toUpdate = new ArrayList<>(normalized.size());
        for (CriterionWeightRow row : normalized) {
            Criterion c = row.getCriterion();
            c.setNormalizedWeight(row.getNormalizedWeight());
            toUpdate.add(c);
        }
        criterionDao.updateWeightsBatch(conn, toUpdate);
    }

    private List<Criterion> findAllActiveOnConnection(Connection conn) throws SQLException {
        String sql = "SELECT id, code, name, description, type, raw_weight, normalized_weight, is_active "
                + "FROM criteria WHERE is_active = 1 ORDER BY code ASC";
        try (var ps = conn.prepareStatement(sql);
             var rs = ps.executeQuery()) {
            List<Criterion> list = new ArrayList<>();
            while (rs.next()) {
                Criterion c = new Criterion();
                c.setId(rs.getLong("id"));
                c.setCode(rs.getString("code"));
                c.setName(rs.getString("name"));
                c.setDescription(rs.getString("description"));
                c.setType(CriterionType.fromCode(rs.getString("type")));
                c.setRawWeight(rs.getDouble("raw_weight"));
                c.setNormalizedWeight(rs.getDouble("normalized_weight"));
                c.setActive(rs.getInt("is_active") == 1);
                list.add(c);
            }
            return list;
        }
    }

    private void validateRawWeight(String code, double rawWeight) {
        if (Double.isNaN(rawWeight) || Double.isInfinite(rawWeight)
                || rawWeight < MIN_RAW_WEIGHT || rawWeight > MAX_RAW_WEIGHT) {
            throw new ValidationException(
                    "Bobot kriteria " + code + " harus bernilai antara 1 hingga 100.");
        }
    }

    private String validateCode(String code, String fieldName) {
        if (code == null || code.isBlank()) {
            throw new ValidationException(fieldName + " wajib diisi.");
        }
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private String validateRequiredText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " wajib diisi.");
        }
        return value.trim();
    }
}
