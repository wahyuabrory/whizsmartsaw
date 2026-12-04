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
 * Layanan pengelolaan master unit pelayanan, tampilan 5 dimensi SERVQUAL terkunci,
 * dan uraian aspek kuesioner (Tabel 4.11 KF-03 & KF-04).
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

    public List<ServqualCriterion> listCriteria() {
        return masterDataRepository.findAllCriteria();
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
