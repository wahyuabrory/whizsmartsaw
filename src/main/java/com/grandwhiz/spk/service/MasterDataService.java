package com.grandwhiz.spk.service;

import com.grandwhiz.spk.model.QuestionnaireItemView;
import com.grandwhiz.spk.model.ServiceUnit;
import com.grandwhiz.spk.model.ServqualCriterion;
import com.grandwhiz.spk.repository.MasterDataRepository;
import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.ValidationException;
import java.util.List;
import java.util.Objects;

/**
 * Layanan pengelolaan master unit pelayanan, kriteria fleksibel Benefit/Cost dengan bobot bawaan,
 * dan uraian aspek kuesioner (Iterasi 2: EV-01, EV-02, EV-03).
 */
public class MasterDataService {

    private final MasterDataRepository masterDataRepository;

    public MasterDataService(MasterDataRepository masterDataRepository) {
        this.masterDataRepository = Objects.requireNonNull(
                masterDataRepository, "MasterDataRepository tidak boleh null");
    }

    public List<ServiceUnit> listAllUnits() {
        return masterDataRepository.findAllUnits();
    }

    public List<ServiceUnit> listActiveUnits() {
        return masterDataRepository.findActiveUnits();
    }

    public List<ServqualCriterion> listAllCriteria() {
        return masterDataRepository.findAllCriteria();
    }

    public List<ServqualCriterion> listActiveCriteria() {
        return masterDataRepository.findActiveCriteria();
    }

    /**
     * Mengembalikan daftar kriteria aktif terurut untuk proses perhitungan dan impor.
     */
    public List<ServqualCriterion> listCriteria() {
        return masterDataRepository.findActiveCriteria();
    }

    public ServqualCriterion createCriterion(
            String code,
            String name,
            String attributeType,
            int defaultWeight,
            int sortOrder,
            String description) {
        AuthorizationGuard.requireAdmin();
        String normCode = validateCriterionCode(code);
        String normName = validateCriterionName(name);
        String normAttr = validateAttributeType(attributeType);
        validateDefaultWeight(defaultWeight);
        if (masterDataRepository.findCriterionByCode(normCode).isPresent()) {
            throw new ValidationException("Kode kriteria '" + normCode + "' sudah digunakan.");
        }
        int safeOrder = Math.max(1, sortOrder);
        ServqualCriterion created = masterDataRepository.saveCriterion(
                normCode, normName, normAttr, defaultWeight, safeOrder,
                description == null ? "" : description.trim());
        AppEventBus.publish(EventType.CRITERIA_UPDATED);
        AppEventBus.publish(EventType.ALTERNATIVES_UPDATED);
        return created;
    }

    public ServqualCriterion updateCriterion(
            long criterionId,
            String code,
            String name,
            String attributeType,
            int defaultWeight,
            int sortOrder,
            String description) {
        AuthorizationGuard.requireAdmin();
        ServqualCriterion existing = masterDataRepository.findCriterionById(criterionId)
                .orElseThrow(() -> new ValidationException("Kriteria penilaian tidak ditemukan."));
        String normCode = validateCriterionCode(code);
        String normName = validateCriterionName(name);
        String normAttr = validateAttributeType(attributeType);
        validateDefaultWeight(defaultWeight);

        if (!existing.code().equalsIgnoreCase(normCode)
                && masterDataRepository.findCriterionByCode(normCode).isPresent()) {
            throw new ValidationException("Kode kriteria '" + normCode + "' sudah digunakan kriteria lain.");
        }
        int safeOrder = Math.max(1, sortOrder);
        ServqualCriterion updated = masterDataRepository.updateCriterion(
                criterionId, normCode, normName, normAttr, defaultWeight, safeOrder,
                description == null ? "" : description.trim());
        AppEventBus.publish(EventType.CRITERIA_UPDATED);
        AppEventBus.publish(EventType.ALTERNATIVES_UPDATED);
        return updated;
    }

    public boolean toggleCriterionActive(long criterionId, boolean active) {
        AuthorizationGuard.requireAdmin();
        ServqualCriterion target = masterDataRepository.findCriterionById(criterionId)
                .orElseThrow(() -> new ValidationException("Kriteria penilaian tidak ditemukan."));
        if (!active && target.active()) {
            int activeCount = masterDataRepository.countActiveCriteria();
            if (activeCount <= 2) {
                throw new ValidationException("Minimal dua kriteria penilaian harus tetap berstatus Aktif.");
            }
        }
        boolean usedInFinal = masterDataRepository.isCriterionReferencedInFinalSnapshot(criterionId);
        masterDataRepository.setCriterionActive(criterionId, active);
        AppEventBus.publish(EventType.CRITERIA_UPDATED);
        AppEventBus.publish(EventType.ALTERNATIVES_UPDATED);
        return usedInFinal;
    }

    public List<QuestionnaireItemView> listQuestionnaireItems(Long filterUnitId) {
        return masterDataRepository.findAllQuestionnaireItemViews(filterUnitId);
    }

    public ServiceUnit createUnit(String code, String name, String description, int sortOrder) {
        AuthorizationGuard.requireAdmin();
        String normCode = validateUnitCode(code);
        String normName = validateUnitName(name);
        if (masterDataRepository.findUnitByCode(normCode).isPresent()) {
            throw new ValidationException("Kode unit '" + normCode + "' sudah digunakan.");
        }
        int safeOrder = Math.max(1, sortOrder);
        ServiceUnit created = masterDataRepository.insertUnitWithDefaultItems(
                normCode, normName, description == null ? "" : description.trim(), safeOrder);
        AppEventBus.publish(EventType.ALTERNATIVES_UPDATED);
        return created;
    }

    public ServiceUnit updateUnit(long unitId, String code, String name, String description, int sortOrder) {
        AuthorizationGuard.requireAdmin();
        ServiceUnit existing = masterDataRepository.findUnitById(unitId)
                .orElseThrow(() -> new ValidationException("Unit pelayanan tidak ditemukan."));
        String normCode = validateUnitCode(code);
        String normName = validateUnitName(name);

        if (!existing.code().equalsIgnoreCase(normCode)
                && masterDataRepository.findUnitByCode(normCode).isPresent()) {
            throw new ValidationException("Kode unit '" + normCode + "' sudah digunakan unit lain.");
        }
        int safeOrder = Math.max(1, sortOrder);
        ServiceUnit updated = masterDataRepository.updateUnit(
                unitId, normCode, normName, description == null ? "" : description.trim(), safeOrder);
        AppEventBus.publish(EventType.ALTERNATIVES_UPDATED);
        return updated;
    }

    public boolean toggleUnitActive(long unitId, boolean active) {
        AuthorizationGuard.requireAdmin();
        ServiceUnit target = masterDataRepository.findUnitById(unitId)
                .orElseThrow(() -> new ValidationException("Unit pelayanan tidak ditemukan."));
        if (!active && target.active()) {
            long activeCount = masterDataRepository.findActiveUnits().size();
            if (activeCount <= 2) {
                throw new ValidationException("Minimal dua unit pelayanan harus tetap berstatus Aktif.");
            }
        }
        boolean usedInFinal = masterDataRepository.isUnitReferencedInFinalSnapshot(unitId);
        masterDataRepository.setUnitActive(unitId, active);
        AppEventBus.publish(EventType.ALTERNATIVES_UPDATED);
        return usedInFinal;
    }

    public void updateQuestionnaireAspect(long itemId, String aspectStatement) {
        AuthorizationGuard.requireAdmin();
        if (aspectStatement == null || aspectStatement.isBlank()) {
            throw new ValidationException("Uraian aspek pernyataan kuesioner tidak boleh kosong.");
        }
        masterDataRepository.updateQuestionnaireItemStatement(itemId, aspectStatement.trim());
        AppEventBus.publish(EventType.ALTERNATIVES_UPDATED);
    }

    private static String validateCriterionCode(String code) {
        if (code == null || code.isBlank()) {
            throw new ValidationException("Kode kriteria wajib diisi (contoh: C6).");
        }
        String norm = code.trim().toUpperCase();
        if (!norm.matches("[A-Z0-9_-]{2,16}")) {
            throw new ValidationException("Kode kriteria harus 2-16 karakter huruf kapital/angka (misalnya C1..C9).");
        }
        return norm;
    }

    private static String validateCriterionName(String name) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Nama kriteria penilaian wajib diisi.");
        }
        String trimmed = name.trim();
        if (trimmed.length() > 100) {
            throw new ValidationException("Nama kriteria maksimal 100 karakter.");
        }
        return trimmed;
    }

    private static String validateAttributeType(String attr) {
        if (attr == null) {
            throw new ValidationException("Sifat kriteria (Benefit / Cost) wajib dipilih.");
        }
        String up = attr.trim().toUpperCase();
        if (!"BENEFIT".equals(up) && !"COST".equals(up)) {
            throw new ValidationException("Sifat kriteria harus BENEFIT atau COST.");
        }
        return up;
    }

    private static void validateDefaultWeight(int weight) {
        if (weight < 1 || weight > 100) {
            throw new ValidationException("Bobot bawaan kriteria harus bilangan bulat antara 1 sampai 100.");
        }
    }

    private static String validateUnitCode(String code) {
        if (code == null || code.isBlank()) {
            throw new ValidationException("Kode unit wajib diisi (contoh: A7).");
        }
        String norm = code.trim().toUpperCase();
        if (!norm.matches("[A-Z0-9_-]{2,16}")) {
            throw new ValidationException("Kode unit harus 2-16 karakter huruf kapital/angka (misalnya A1..A9).");
        }
        return norm;
    }

    private static String validateUnitName(String name) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Nama unit pelayanan wajib diisi.");
        }
        return name.trim();
    }
}
