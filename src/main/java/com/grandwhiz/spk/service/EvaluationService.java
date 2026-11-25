package com.grandwhiz.spk.service;

import com.grandwhiz.spk.config.DatabaseManager;
import com.grandwhiz.spk.dao.CalculationResultDao;
import com.grandwhiz.spk.dao.CriterionDao;
import com.grandwhiz.spk.dao.EvaluationPeriodDao;
import com.grandwhiz.spk.dao.EvaluationScoreDao;
import com.grandwhiz.spk.dao.ServiceAlternativeDao;
import com.grandwhiz.spk.model.CalculationResult;
import com.grandwhiz.spk.model.Criterion;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.EvaluationScore;
import com.grandwhiz.spk.model.ServiceAlternative;
import com.grandwhiz.spk.model.SmartSawCalculationOutput;
import com.grandwhiz.spk.model.SmartSawCalculationOutput.RankedAlternativeRow;
import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.AppEventBus.EventType;
import com.grandwhiz.spk.util.SessionContext;
import com.grandwhiz.spk.util.ValidationException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Layanan pengelolaan periode evaluasi, matriks skor kepuasan,
 * eksekusi kalkulasi SMART-SAW, dan rekonstruksi hasil historis.
 */
public class EvaluationService {

    private final DatabaseManager dbManager;
    private final EvaluationPeriodDao periodDao;
    private final EvaluationScoreDao scoreDao;
    private final CalculationResultDao resultDao;
    private final CriterionDao criterionDao;
    private final ServiceAlternativeDao alternativeDao;
    private final SmartSawCalculatorService calculatorService;

    public EvaluationService(
            DatabaseManager dbManager,
            EvaluationPeriodDao periodDao,
            EvaluationScoreDao scoreDao,
            CalculationResultDao resultDao,
            CriterionDao criterionDao,
            ServiceAlternativeDao alternativeDao,
            SmartSawCalculatorService calculatorService) {
        this.dbManager = Objects.requireNonNull(dbManager, "DatabaseManager tidak boleh null");
        this.periodDao = Objects.requireNonNull(periodDao, "EvaluationPeriodDao tidak boleh null");
        this.scoreDao = Objects.requireNonNull(scoreDao, "EvaluationScoreDao tidak boleh null");
        this.resultDao = Objects.requireNonNull(resultDao, "CalculationResultDao tidak boleh null");
        this.criterionDao = Objects.requireNonNull(criterionDao, "CriterionDao tidak boleh null");
        this.alternativeDao = Objects.requireNonNull(alternativeDao, "ServiceAlternativeDao tidak boleh null");
        this.calculatorService = Objects.requireNonNull(calculatorService, "SmartSawCalculatorService tidak boleh null");
    }

    public List<EvaluationPeriod> listAllPeriods() {
        return periodDao.findAll();
    }

    public Optional<EvaluationPeriod> getActivePeriod() {
        return periodDao.findActive();
    }

    public EvaluationPeriod createPeriod(
            String periodCode,
            String title,
            LocalDate startDate,
            LocalDate endDate,
            boolean setAsActive) {
        AuthorizationGuard.requireAdmin();

        String cleanCode = validateRequired(periodCode, "Kode periode");
        String cleanTitle = validateRequired(title, "Judul periode");
        validateDateRange(startDate, endDate);

        if (periodDao.findByCode(cleanCode).isPresent()) {
            throw new ValidationException("Kode periode '" + cleanCode + "' sudah digunakan.");
        }

        boolean shouldActivate = setAsActive || periodDao.findAll().isEmpty();

        EvaluationPeriod inserted = periodDao.insert(
                new EvaluationPeriod(0, cleanCode, cleanTitle, startDate, endDate, shouldActivate, null));
        if (shouldActivate) {
            periodDao.setActivePeriod(inserted.getId());
            inserted.setActive(true);
            SessionContext.setActivePeriod(inserted);
        }

        AppEventBus.publish(EventType.PERIOD_CHANGED);
        return inserted;
    }

    public void updatePeriod(
            long periodId,
            String periodCode,
            String title,
            LocalDate startDate,
            LocalDate endDate) {
        AuthorizationGuard.requireAdmin();

        EvaluationPeriod existing = periodDao.findById(periodId)
                .orElseThrow(() -> new ValidationException("Periode evaluasi tidak ditemukan."));

        String cleanCode = validateRequired(periodCode, "Kode periode");
        String cleanTitle = validateRequired(title, "Judul periode");
        validateDateRange(startDate, endDate);

        periodDao.findByCode(cleanCode).ifPresent(other -> {
            if (other.getId() != periodId) {
                throw new ValidationException("Kode periode '" + cleanCode + "' sudah dipakai periode lain.");
            }
        });

        existing.setPeriodCode(cleanCode);
        existing.setTitle(cleanTitle);
        existing.setStartDate(startDate);
        existing.setEndDate(endDate);
        periodDao.update(existing);

        EvaluationPeriod currentActive = SessionContext.getActivePeriod();
        if (currentActive != null && currentActive.getId() == periodId) {
            SessionContext.setActivePeriod(existing);
        }
        AppEventBus.publish(EventType.PERIOD_CHANGED);
    }

    public EvaluationPeriod activatePeriod(long periodId) {
        AuthorizationGuard.requireAdmin();
        EvaluationPeriod target = periodDao.findById(periodId)
                .orElseThrow(() -> new ValidationException("Periode evaluasi tidak ditemukan."));

        periodDao.setActivePeriod(periodId);
        target.setActive(true);
        SessionContext.setActivePeriod(target);
        AppEventBus.publish(EventType.PERIOD_CHANGED);
        return target;
    }

    public List<EvaluationScore> getScoresForPeriod(long periodId) {
        return scoreDao.findByPeriodId(periodId);
    }

    public void saveScores(long periodId, List<EvaluationScore> scores) {
        AuthorizationGuard.requireAdmin();
        periodDao.findById(periodId)
                .orElseThrow(() -> new ValidationException("Periode evaluasi tidak ditemukan."));

        if (scores == null || scores.isEmpty()) {
            throw new ValidationException("Tidak ada data skor yang dikirim untuk disimpan.");
        }

        for (EvaluationScore s : scores) {
            double val = s.getScoreValue();
            if (Double.isNaN(val) || Double.isInfinite(val)
                    || val < SmartSawCalculatorService.MIN_SCORE
                    || val > SmartSawCalculatorService.MAX_SCORE) {
                throw new ValidationException("Setiap nilai skor persepsi harus berada pada rentang 1.00 hingga 5.00.");
            }
            if (s.getRespondentCount() < 0) {
                throw new ValidationException("Jumlah responden tidak boleh bernilai negatif.");
            }
        }

        scoreDao.upsertBatch(periodId, scores);
        AppEventBus.publish(EventType.SCORES_UPDATED);
    }

    public SmartSawCalculationOutput calculateAndSave(long periodId) {
        AuthorizationGuard.requireAdmin();
        periodDao.findById(periodId)
                .orElseThrow(() -> new ValidationException("Periode evaluasi tidak ditemukan."));

        List<Criterion> criteria = criterionDao.findAllActive();
        List<ServiceAlternative> alternatives = alternativeDao.findAllActive();
        List<EvaluationScore> scores = scoreDao.findByPeriodId(periodId);

        SmartSawCalculationOutput output = calculatorService.calculate(criteria, alternatives, scores);
        List<CalculationResult> persistedRows = toCalculationResults(periodId, output);
        Instant calculatedAt = Instant.now();

        dbManager.executeInTransaction(conn -> {
            resultDao.replaceForPeriod(conn, periodId, persistedRows);
            periodDao.updateCalculatedAt(conn, periodId, calculatedAt);
            return null;
        });

        EvaluationPeriod active = SessionContext.getActivePeriod();
        if (active != null && active.getId() == periodId) {
            periodDao.findById(periodId).ifPresent(SessionContext::setActivePeriod);
        }

        AppEventBus.publish(EventType.CALCULATION_UPDATED);
        return output;
    }

    public Optional<SmartSawCalculationOutput> loadSavedCalculationOutput(long periodId) {
        List<CalculationResult> savedResults = resultDao.findByPeriodIdOrderedByRank(periodId);
        if (savedResults.isEmpty()) {
            return Optional.empty();
        }

        String snapshotJson = savedResults.get(0).getSmartWeightsSnapshotJson();
        List<Criterion> snapshotCriteria = SmartWeightSnapshotCodec.decode(snapshotJson);

        Map<Long, ServiceAlternative> allAltMap = new LinkedHashMap<>();
        for (ServiceAlternative alt : alternativeDao.findAll()) {
            allAltMap.put(alt.getId(), alt);
        }

        List<ServiceAlternative> evaluatedAlternatives = new ArrayList<>(savedResults.size());
        for (CalculationResult result : savedResults) {
            ServiceAlternative alt = allAltMap.get(result.getAlternativeId());
            if (alt != null) {
                evaluatedAlternatives.add(alt);
            }
        }
        evaluatedAlternatives.sort(Comparator.comparing(ServiceAlternative::getCode));

        if (evaluatedAlternatives.size() < 2) {
            return Optional.empty();
        }

        List<EvaluationScore> scores = scoreDao.findByPeriodId(periodId);
        return Optional.of(calculatorService.calculate(snapshotCriteria, evaluatedAlternatives, scores));
    }

    private List<CalculationResult> toCalculationResults(long periodId, SmartSawCalculationOutput output) {
        List<CalculationResult> rows = new ArrayList<>(output.getRankedAlternatives().size());
        for (RankedAlternativeRow r : output.getRankedAlternatives()) {
            CalculationResult item = new CalculationResult();
            item.setPeriodId(periodId);
            item.setAlternativeId(r.getAlternative().getId());
            item.setPreferenceScore(r.getPreferenceScore());
            item.setRankPosition(r.getRankPosition());
            item.setStatusLabel(r.getStatusLabel());
            item.setWeakestCriterionCode(r.getWeakestCriterionCode());
            item.setWeakestCriterionScore(r.getWeakestCriterionScore());
            item.setSmartWeightsSnapshotJson(output.getSmartWeightsSnapshotJson());
            rows.add(item);
        }
        return rows;
    }

    private String validateRequired(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " wajib diisi.");
        }
        return value.trim();
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new ValidationException("Tanggal mulai dan tanggal selesai periode wajib diisi.");
        }
        if (endDate.isBefore(startDate)) {
            throw new ValidationException("Tanggal selesai tidak boleh lebih awal dari tanggal mulai.");
        }
    }
}
