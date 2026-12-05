package com.grandwhiz.spk.service;

import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.ImportPreviewResult;
import com.grandwhiz.spk.model.PeriodComparisonRow;
import com.grandwhiz.spk.model.PeriodStatus;
import com.grandwhiz.spk.model.PeriodWeight;
import com.grandwhiz.spk.model.SawCalculationCriterionValue;
import com.grandwhiz.spk.model.SawCalculationDetail;
import com.grandwhiz.spk.model.SawCalculationRun;
import com.grandwhiz.spk.model.ServiceUnit;
import com.grandwhiz.spk.model.ServqualCriterion;
import com.grandwhiz.spk.model.SmartSawOutput;
import com.grandwhiz.spk.model.SourceType;
import com.grandwhiz.spk.model.SurveyRespondent;
import com.grandwhiz.spk.model.UnitCompletenessSummary;
import com.grandwhiz.spk.model.UnitRawAggregate;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.repository.CalculationRepository;
import com.grandwhiz.spk.repository.MasterDataRepository;
import com.grandwhiz.spk.repository.PeriodRepository;
import com.grandwhiz.spk.repository.SurveyRepository;
import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.ValidationException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Layanan orkestrasi evaluasi periode, pewarisan dan penyesuaian bobot SMART,
 * entri/impor kuesioner kriteria dinamis, perhitungan & finalisasi SMART-SAW, serta perbandingan FINAL.
 */
public class EvaluationService {

    private final PeriodRepository periodRepository;
    private final MasterDataRepository masterDataRepository;
    private final SurveyRepository surveyRepository;
    private final CalculationRepository calculationRepository;
    private final SmartSawCalculator calculator;

    public EvaluationService(
            PeriodRepository periodRepository,
            MasterDataRepository masterDataRepository,
            SurveyRepository surveyRepository,
            CalculationRepository calculationRepository,
            SmartSawCalculator calculator) {
        this.periodRepository = Objects.requireNonNull(periodRepository);
        this.masterDataRepository = Objects.requireNonNull(masterDataRepository);
        this.surveyRepository = Objects.requireNonNull(surveyRepository);
        this.calculationRepository = Objects.requireNonNull(calculationRepository);
        this.calculator = Objects.requireNonNull(calculator);
    }

    public List<EvaluationPeriod> listAllPeriods() {
        return periodRepository.findAllPeriods();
    }

    public List<EvaluationPeriod> listFinalPeriods() {
        return periodRepository.findFinalPeriods();
    }

    public int countFinalPeriods() {
        return periodRepository.countFinalPeriods();
    }

    public Optional<EvaluationPeriod> findPeriodById(long periodId) {
        return periodRepository.findById(periodId);
    }

    public int countRespondents(long periodId) {
        return periodRepository.countDistinctRespondentsByPeriod(periodId);
    }

    public EvaluationPeriod createPeriod(String periodCode, String periodName, LocalDate startDate, LocalDate endDate) {
        AuthorizationGuard.requireAdmin();
        String code = validatePeriodCode(periodCode);
        String name = validatePeriodName(periodName);
        validateDateRange(startDate, endDate);
        if (periodRepository.findByCode(code).isPresent()) {
            throw new ValidationException("Kode periode '" + code + "' sudah digunakan.");
        }
        EvaluationPeriod created = periodRepository.insertPeriodWithDefaultWeights(code, name, startDate, endDate);
        AppEventBus.publish(EventType.PERIOD_CHANGED);
        return created;
    }

    public EvaluationPeriod updatePeriod(
            long periodId, String periodCode, String periodName, LocalDate startDate, LocalDate endDate) {
        AuthorizationGuard.requireAdmin();
        EvaluationPeriod existing = requireEditablePeriod(periodId);
        String code = validatePeriodCode(periodCode);
        String name = validatePeriodName(periodName);
        validateDateRange(startDate, endDate);
        if (!existing.periodCode().equalsIgnoreCase(code) && periodRepository.findByCode(code).isPresent()) {
            throw new ValidationException("Kode periode '" + code + "' sudah digunakan periode lain.");
        }
        EvaluationPeriod updated = periodRepository.updatePeriod(periodId, code, name, startDate, endDate);
        AppEventBus.publish(EventType.PERIOD_CHANGED);
        return updated;
    }

    public List<PeriodWeight> listPeriodWeights(long periodId) {
        Optional<EvaluationPeriod> periodOpt = periodRepository.findById(periodId);
        if (periodOpt.isPresent() && periodOpt.get().isFinal()) {
            List<PeriodWeight> storedFinal = periodRepository.findWeightsByPeriodId(periodId, true);
            if (!storedFinal.isEmpty()) {
                return storedFinal;
            }
        }
        List<PeriodWeight> stored = periodRepository.findWeightsByPeriodId(periodId, false);
        List<ServqualCriterion> activeCriteria = masterDataRepository.findActiveCriteria();
        if (stored.size() == activeCriteria.size() && !stored.isEmpty()) {
            return stored;
        }
        if (activeCriteria.size() >= 2) {
            int[] raw = new int[activeCriteria.size()];
            Map<Long, Integer> storedMap = new LinkedHashMap<>();
            for (PeriodWeight pw : stored) {
                storedMap.put(pw.criteriaId(), pw.rawWeight());
            }
            for (int i = 0; i < activeCriteria.size(); i++) {
                ServqualCriterion c = activeCriteria.get(i);
                raw[i] = storedMap.getOrDefault(c.id(), c.defaultWeight());
            }
            return calculator.normalizeWeights(periodId, activeCriteria, raw);
        }
        return stored;
    }

    public List<PeriodWeight> savePeriodWeights(long periodId, int[] rawWeights1to100) {
        AuthorizationGuard.requireAdmin();
        requireEditablePeriod(periodId);
        List<ServqualCriterion> activeCriteria = masterDataRepository.findActiveCriteria();
        List<PeriodWeight> normalized = calculator.normalizeWeights(periodId, activeCriteria, rawWeights1to100);
        List<PeriodWeight> saved = periodRepository.saveWeights(periodId, normalized);
        AppEventBus.publish(EventType.CRITERIA_UPDATED);
        return saved;
    }

    /**
     * Menyalin kembali seluruh nilai bobot bawaan dari master kriteria ke periode DRAFT terkait (EV-03).
     */
    public List<PeriodWeight> copyDefaultWeightsToDraft(long periodId) {
        AuthorizationGuard.requireAdmin();
        requireEditablePeriod(periodId);
        List<PeriodWeight> reset = periodRepository.resetPeriodWeightsToDefault(periodId);
        AppEventBus.publish(EventType.CRITERIA_UPDATED);
        return reset;
    }

    public List<UnitCompletenessSummary> getUnitCompleteness(long periodId) {
        return surveyRepository.findUnitCompleteness(periodId);
    }

    public List<SurveyRespondent> listRespondents(long periodId) {
        return surveyRepository.findRespondentsByPeriod(periodId);
    }

    public void saveManualRespondentScores(
            long periodId,
            String respondentCode,
            long serviceUnitId,
            int[] scores1to5) {
        AuthorizationGuard.requireAdmin();
        requireEditablePeriod(periodId);

        if (respondentCode == null || respondentCode.isBlank()) {
            throw new ValidationException("Kode responden wajib diisi (contoh: R51).");
        }
        String normResp = respondentCode.trim().toUpperCase();
        List<ServqualCriterion> criteria = masterDataRepository.findActiveCriteria();
        if (criteria.size() < 2) {
            throw new ValidationException("Minimal dua kriteria penilaian aktif wajib tersedia.");
        }
        if (scores1to5 == null || scores1to5.length != criteria.size()) {
            throw new ValidationException(
                    "Seluruh skor kriteria aktif (" + criteria.size() + " aspek) wajib diisi.");
        }
        Map<Long, Integer> scoreMap = new LinkedHashMap<>();
        for (int j = 0; j < criteria.size(); j++) {
            int val = scores1to5[j];
            if (val < 1 || val > 5) {
                throw new ValidationException(
                        "Skor aspek " + criteria.get(j).code() + " harus bilangan bulat 1 sampai 5.");
            }
            scoreMap.put(criteria.get(j).id(), val);
        }

        surveyRepository.saveSingleRespondentScores(periodId, normResp, serviceUnitId, SourceType.MANUAL, scoreMap);
        AppEventBus.publish(EventType.SCORES_UPDATED);
    }

    public int applyImportResult(long periodId, ImportPreviewResult preview) {
        AuthorizationGuard.requireAdmin();
        requireEditablePeriod(periodId);
        if (preview == null || preview.hasErrors()) {
            throw new ValidationException("Berkas impor masih memiliki baris yang tidak valid dan tidak dapat disimpan.");
        }
        if (preview.validRows().isEmpty()) {
            throw new ValidationException("Tidak ada baris valid untuk disimpan.");
        }
        List<ServiceUnit> activeUnits = masterDataRepository.findActiveUnits();
        Map<String, Long> unitIdByCode = new LinkedHashMap<>();
        for (ServiceUnit u : activeUnits) {
            unitIdByCode.put(u.code().toUpperCase(), u.id());
        }
        List<ServqualCriterion> criteria = masterDataRepository.findActiveCriteria();
        surveyRepository.saveImportedBatch(
                periodId, preview.sourceType(), preview.validRows(), unitIdByCode, criteria);
        AppEventBus.publish(EventType.SCORES_UPDATED);
        return preview.validRows().size();
    }

    public void clearPeriodSurveyData(long periodId) {
        AuthorizationGuard.requireAdmin();
        requireEditablePeriod(periodId);
        surveyRepository.clearScoresForPeriod(periodId);
        AppEventBus.publish(EventType.SCORES_UPDATED);
    }

    /**
     * Memeriksa prasyarat lengkap perhitungan SMART-SAW (>= 2 unit, >= 2 kriteria aktif, bobot, responden)
     * dan menjalankan eksekusi/finalisasi transaksional lengkap beserta snapshot kriteria dinamis.
     */
    public SmartSawOutput executeCalculation(long periodId, boolean finalizePeriod, String notes) {
        User actor = AuthorizationGuard.requireAdmin();
        EvaluationPeriod period = requireEditablePeriod(periodId);

        List<ServiceUnit> activeUnits = masterDataRepository.findActiveUnits();
        if (activeUnits.size() < 2) {
            throw new ValidationException("Minimal dua unit layanan aktif diperlukan untuk menjalankan penilaian.");
        }

        List<ServqualCriterion> activeCriteria = masterDataRepository.findActiveCriteria();
        if (activeCriteria.size() < 2) {
            throw new ValidationException("Minimal dua kriteria penilaian aktif diperlukan untuk menjalankan perhitungan.");
        }

        List<PeriodWeight> weights = listPeriodWeights(periodId);
        if (weights.size() < 2) {
            throw new ValidationException("Bobot prioritas kriteria untuk periode " + period.periodCode() + " belum siap.");
        }

        List<UnitCompletenessSummary> completeness = surveyRepository.findUnitCompleteness(periodId);
        List<String> incompleteUnits = new ArrayList<>();
        for (UnitCompletenessSummary s : completeness) {
            if (!s.isComplete()) {
                incompleteUnits.add(s.unitCode());
            }
        }
        if (!incompleteUnits.isEmpty()) {
            throw new ValidationException(
                    "Setiap unit layanan aktif wajib memiliki minimal 1 responden. Belum terisi: "
                            + String.join(", ", incompleteUnits));
        }

        List<UnitRawAggregate> rawAggregates = surveyRepository.findAggregatedMatrix(periodId, activeCriteria);
        SawCalculationRun draftMeta = new SawCalculationRun(
                0L, periodId, actor.id(), actor.fullName(), Instant.now(), finalizePeriod, notes);
        SmartSawOutput calculated = calculator.calculate(rawAggregates, weights, draftMeta);

        SawCalculationRun savedRun = calculationRepository.saveCalculationRun(
                periodId,
                actor.id(),
                finalizePeriod,
                notes != null && !notes.isBlank()
                        ? notes.trim()
                        : (finalizePeriod ? "Finalisasi resmi periode " + period.periodCode()
                                          : "Perhitungan periode " + period.periodCode()),
                calculated.rankedDetails(),
                finalizePeriod);

        if (finalizePeriod) {
            AppEventBus.publish(EventType.PERIOD_CHANGED);
        }
        AppEventBus.publish(EventType.CALCULATION_UPDATED);

        List<SawCalculationDetail> savedDetails = calculationRepository.findDetailsByRunId(savedRun.id());
        return new SmartSawOutput(
                savedRun,
                calculated.weights(),
                calculated.columnMaxValues(),
                savedDetails,
                calculated.averagePreferenceScore());
    }

    /**
     * Memuat hasil perhitungan tersimpan (prioritas run resmi FINAL, atau run terakhir pada DRAFT).
     */
    public Optional<SmartSawOutput> loadStoredOutput(long periodId) {
        Optional<EvaluationPeriod> periodOpt = periodRepository.findById(periodId);
        if (periodOpt.isEmpty()) {
            return Optional.empty();
        }
        boolean finalOnly = periodOpt.get().status() == PeriodStatus.FINAL;
        Optional<SawCalculationRun> runOpt = calculationRepository.findLatestRunByPeriod(periodId, finalOnly);
        if (runOpt.isEmpty()) {
            return Optional.empty();
        }
        SawCalculationRun run = runOpt.get();
        List<SawCalculationDetail> details = calculationRepository.findDetailsByRunId(run.id());
        if (details.isEmpty()) {
            return Optional.empty();
        }

        List<PeriodWeight> weights = reconstructWeightsSnapshot(periodId, details.getFirst());
        int m = weights.size();
        double[] colExtremes = new double[m];
        for (int j = 0; j < m; j++) {
            colExtremes[j] = weights.get(j).isCost() ? Double.MAX_VALUE : 0.0;
        }
        for (SawCalculationDetail d : details) {
            double[] avgs = d.averagesArray();
            for (int j = 0; j < Math.min(m, avgs.length); j++) {
                if (weights.get(j).isCost()) {
                    if (avgs[j] > 0.0 && avgs[j] < colExtremes[j]) {
                        colExtremes[j] = avgs[j];
                    }
                } else if (avgs[j] > colExtremes[j]) {
                    colExtremes[j] = avgs[j];
                }
            }
        }
        double avgVi = details.stream().mapToDouble(SawCalculationDetail::preferenceScore).average().orElse(0.0);
        return Optional.of(new SmartSawOutput(run, weights, colExtremes, details, avgVi));
    }

    private List<PeriodWeight> reconstructWeightsSnapshot(long periodId, SawCalculationDetail sample) {
        if (!sample.criterionValues().isEmpty()) {
            List<PeriodWeight> snapshotWeights = new ArrayList<>(sample.criterionValues().size());
            for (SawCalculationCriterionValue cv : sample.criterionValues()) {
                snapshotWeights.add(new PeriodWeight(
                        0L,
                        periodId,
                        cv.criteriaId(),
                        cv.criteriaCode(),
                        cv.criteriaName(),
                        cv.attributeType(),
                        cv.rawWeight(),
                        cv.normalizedWeight()));
            }
            return snapshotWeights;
        }
        return listPeriodWeights(periodId);
    }

    /**
     * Membandingkan hasil dua periode FINAL yang berbeda secara berdampingan (EV-05).
     */
    public List<PeriodComparisonRow> compareFinalPeriods(long firstPeriodId, long secondPeriodId) {
        if (firstPeriodId == secondPeriodId) {
            throw new ValidationException("Pilih dua periode berstatus FINAL yang berbeda untuk dibandingkan.");
        }
        SmartSawOutput outA = loadStoredOutput(firstPeriodId)
                .orElseThrow(() -> new ValidationException("Hasil resmi periode pertama belum tersedia."));
        SmartSawOutput outB = loadStoredOutput(secondPeriodId)
                .orElseThrow(() -> new ValidationException("Hasil resmi periode kedua belum tersedia."));

        Map<String, SawCalculationDetail> mapA = new LinkedHashMap<>();
        for (SawCalculationDetail d : outA.rankedDetails()) {
            mapA.put(d.unitCode(), d);
        }
        Map<String, SawCalculationDetail> mapB = new LinkedHashMap<>();
        for (SawCalculationDetail d : outB.rankedDetails()) {
            mapB.put(d.unitCode(), d);
        }

        List<ServiceUnit> allUnits = masterDataRepository.findAllUnits();
        List<PeriodComparisonRow> rows = new ArrayList<>();
        for (ServiceUnit unit : allUnits) {
            SawCalculationDetail dA = mapA.get(unit.code());
            SawCalculationDetail dB = mapB.get(unit.code());
            if (dA == null && dB == null) {
                continue;
            }
            Double sA = dA != null ? dA.preferenceScore() : null;
            Integer rA = dA != null ? dA.rankPosition() : null;
            Double sB = dB != null ? dB.preferenceScore() : null;
            Integer rB = dB != null ? dB.rankPosition() : null;
            Double delta = (sA != null && sB != null) ? (sB - sA) : null;
            String unitName = dB != null ? dB.unitNameSnapshot() : dA.unitNameSnapshot();
            rows.add(new PeriodComparisonRow(unit.code(), unitName, sA, rA, sB, rB, delta));
        }
        return rows;
    }

    private EvaluationPeriod requireEditablePeriod(long periodId) {
        EvaluationPeriod period = periodRepository.findById(periodId)
                .orElseThrow(() -> new ValidationException("Periode evaluasi tidak ditemukan."));
        if (period.isFinal()) {
            throw new ValidationException(
                    "Periode " + period.periodCode() + " sudah berstatus FINAL dan terkunci dari perubahan.");
        }
        return period;
    }

    private static String validatePeriodCode(String code) {
        if (code == null || code.isBlank()) {
            throw new ValidationException("Kode periode wajib diisi (contoh: 2026-Q4).");
        }
        String norm = code.trim().toUpperCase();
        if (!norm.matches("[A-Z0-9_-]{3,40}")) {
            throw new ValidationException("Kode periode harus 3-40 karakter huruf/angka/tanda hubung.");
        }
        return norm;
    }

    private static String validatePeriodName(String name) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Nama periode wajib diisi.");
        }
        return name.trim();
    }

    private static void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new ValidationException("Tanggal selesai periode tidak boleh mendahului tanggal mulai.");
        }
    }
}
