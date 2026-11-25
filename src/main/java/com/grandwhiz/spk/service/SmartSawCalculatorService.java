package com.grandwhiz.spk.service;

import com.grandwhiz.spk.model.Criterion;
import com.grandwhiz.spk.model.CriterionType;
import com.grandwhiz.spk.model.EvaluationScore;
import com.grandwhiz.spk.model.ServiceAlternative;
import com.grandwhiz.spk.model.SmartSawCalculationOutput;
import com.grandwhiz.spk.model.SmartSawCalculationOutput.CriterionWeightRow;
import com.grandwhiz.spk.model.SmartSawCalculationOutput.RankedAlternativeRow;
import com.grandwhiz.spk.util.CalculationException;
import com.grandwhiz.spk.util.ValidationException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Mesin perhitungan murni kombinasi metode SMART (pembobotan kriteria)
 * dan SAW (normalisasi proporsional & pemeringkatan) tanpa ketergantungan UI atau database.
 */
public class SmartSawCalculatorService {

    public static final double MIN_SCORE = 1.0;
    public static final double MAX_SCORE = 5.0;
    private static final double TIE_EPSILON = 1e-9;

    public List<CriterionWeightRow> normalizeSmartWeights(List<Criterion> criteria) {
        if (criteria == null || criteria.isEmpty()) {
            throw new ValidationException("Daftar kriteria tidak boleh kosong.");
        }

        double totalRawWeight = 0.0;
        for (Criterion criterion : criteria) {
            if (criterion == null) {
                throw new ValidationException("Kriteria tidak valid (null).");
            }
            double rawWeight = criterion.getRawWeight();
            if (Double.isNaN(rawWeight) || Double.isInfinite(rawWeight) || rawWeight <= 0.0) {
                throw new ValidationException(
                        "Bobot kriteria " + criterion.getCode() + " harus lebih besar dari 0.");
            }
            totalRawWeight += rawWeight;
        }

        if (totalRawWeight <= 0.0 || Double.isNaN(totalRawWeight) || Double.isInfinite(totalRawWeight)) {
            throw new CalculationException("Total bobot mentah SMART harus lebih besar dari 0.");
        }

        List<CriterionWeightRow> result = new ArrayList<>(criteria.size());
        for (Criterion criterion : criteria) {
            double normalized = criterion.getRawWeight() / totalRawWeight;
            result.add(new CriterionWeightRow(criterion, criterion.getRawWeight(), normalized));
        }
        return result;
    }

    public SmartSawCalculationOutput calculate(
            List<Criterion> criteria,
            List<ServiceAlternative> alternatives,
            List<EvaluationScore> scores) {
        if (alternatives == null || alternatives.size() < 2) {
            throw new ValidationException("Minimal 2 alternatif layanan aktif diperlukan untuk pemeringkatan.");
        }
        if (scores == null) {
            throw new ValidationException("Data skor evaluasi tidak boleh null.");
        }

        List<CriterionWeightRow> smartWeights = normalizeSmartWeights(criteria);
        int altCount = alternatives.size();
        int critCount = smartWeights.size();

        Map<String, EvaluationScore> scoreLookup = buildScoreLookup(scores);
        double[][] decisionMatrix = new double[altCount][critCount];
        int[][] respondentCounts = new int[altCount][critCount];

        for (int i = 0; i < altCount; i++) {
            ServiceAlternative alt = alternatives.get(i);
            for (int j = 0; j < critCount; j++) {
                Criterion crit = smartWeights.get(j).getCriterion();
                String key = cellKey(alt.getId(), crit.getId());
                EvaluationScore cell = scoreLookup.get(key);
                if (cell == null) {
                    throw new ValidationException(
                            "Skor belum diisi untuk layanan " + alt.getCode() + " (" + alt.getName()
                                    + ") pada kriteria " + crit.getCode() + " (" + crit.getName() + ").");
                }
                double value = cell.getScoreValue();
                if (Double.isNaN(value) || Double.isInfinite(value) || value < MIN_SCORE || value > MAX_SCORE) {
                    throw new ValidationException(
                            "Skor persepsi harus bernilai antara 1.00 hingga 5.00 pada "
                                    + alt.getCode() + " × " + crit.getCode() + " (nilai saat ini: " + value + ").");
                }
                decisionMatrix[i][j] = value;
                respondentCounts[i][j] = Math.max(0, cell.getRespondentCount());
            }
        }

        // Tahap 3: Normalisasi Matriks SAW (R)
        double[] columnExtremes = new double[critCount];
        double[][] normalizedMatrix = new double[altCount][critCount];

        for (int j = 0; j < critCount; j++) {
            Criterion crit = smartWeights.get(j).getCriterion();
            if (crit.getType() == CriterionType.BENEFIT) {
                double max = Double.NEGATIVE_INFINITY;
                for (int i = 0; i < altCount; i++) {
                    if (decisionMatrix[i][j] > max) {
                        max = decisionMatrix[i][j];
                    }
                }
                if (max <= 0.0 || Double.isInfinite(max)) {
                    throw new CalculationException(
                            "Nilai maksimum kolom kriteria " + crit.getCode() + " tidak valid untuk normalisasi BENEFIT.");
                }
                columnExtremes[j] = max;
                for (int i = 0; i < altCount; i++) {
                    normalizedMatrix[i][j] = decisionMatrix[i][j] / max;
                }
            } else {
                double min = Double.POSITIVE_INFINITY;
                for (int i = 0; i < altCount; i++) {
                    if (decisionMatrix[i][j] <= 0.0) {
                        throw new CalculationException(
                                "Nilai skor pada kriteria COST " + crit.getCode() + " harus > 0.");
                    }
                    if (decisionMatrix[i][j] < min) {
                        min = decisionMatrix[i][j];
                    }
                }
                if (Double.isInfinite(min) || min <= 0.0) {
                    throw new CalculationException(
                            "Nilai minimum kolom kriteria " + crit.getCode() + " tidak valid untuk normalisasi COST.");
                }
                columnExtremes[j] = min;
                for (int i = 0; i < altCount; i++) {
                    normalizedMatrix[i][j] = min / decisionMatrix[i][j];
                }
            }
        }

        // Tahap 4: Hitung Nilai Preferensi V_i & Dimensi Terlemah tiap alternatif
        List<AlternativeSummary> summaries = new ArrayList<>(altCount);
        for (int i = 0; i < altCount; i++) {
            ServiceAlternative alt = alternatives.get(i);
            double preference = 0.0;
            double rawSum = 0.0;

            int weakestIdx = 0;
            for (int j = 0; j < critCount; j++) {
                double w = smartWeights.get(j).getNormalizedWeight();
                double r = normalizedMatrix[i][j];
                preference += w * r;
                rawSum += decisionMatrix[i][j];

                if (j > 0 && isWeakerCriterion(i, j, weakestIdx, smartWeights, decisionMatrix, normalizedMatrix)) {
                    weakestIdx = j;
                }
            }

            double avgRaw = rawSum / critCount;
            Criterion weakestCrit = smartWeights.get(weakestIdx).getCriterion();
            summaries.add(new AlternativeSummary(
                    alt,
                    preference,
                    avgRaw,
                    weakestCrit.getCode(),
                    weakestCrit.getName(),
                    decisionMatrix[i][weakestIdx],
                    normalizedMatrix[i][weakestIdx]));
        }

        summaries.sort(Comparator
                .comparingDouble((AlternativeSummary s) -> s.preferenceScore)
                .reversed()
                .thenComparing(Comparator.comparingDouble((AlternativeSummary s) -> s.averageRawScore).reversed())
                .thenComparing(s -> s.alternative.getCode()));

        // Koreksi tie-breaking presisi sangat kecil jika preference selisih <= TIE_EPSILON
        summaries.sort((a, b) -> {
            double diffPref = b.preferenceScore - a.preferenceScore;
            if (Math.abs(diffPref) > TIE_EPSILON) {
                return diffPref > 0 ? 1 : -1;
            }
            double diffAvg = b.averageRawScore - a.averageRawScore;
            if (Math.abs(diffAvg) > TIE_EPSILON) {
                return diffAvg > 0 ? 1 : -1;
            }
            return a.alternative.getCode().compareToIgnoreCase(b.alternative.getCode());
        });

        List<RankedAlternativeRow> rankedRows = new ArrayList<>(altCount);
        for (int idx = 0; idx < summaries.size(); idx++) {
            AlternativeSummary s = summaries.get(idx);
            int rank = idx + 1;
            String status = determineStatusLabel(rank, altCount);
            rankedRows.add(new RankedAlternativeRow(
                    s.alternative,
                    s.preferenceScore,
                    rank,
                    status,
                    s.weakestCode,
                    s.weakestName,
                    s.weakestRawScore,
                    s.weakestNormalizedScore,
                    s.averageRawScore));
        }

        String snapshotJson = SmartWeightSnapshotCodec.encode(smartWeights);
        return new SmartSawCalculationOutput(
                smartWeights,
                alternatives,
                decisionMatrix,
                respondentCounts,
                columnExtremes,
                normalizedMatrix,
                rankedRows,
                snapshotJson);
    }

    public static String determineStatusLabel(int rankPosition, int totalAlternatives) {
        if (rankPosition <= 1) {
            return "Layanan Unggulan";
        }
        if (totalAlternatives >= 2 && rankPosition >= totalAlternatives) {
            return "Prioritas Utama Perbaikan";
        }
        int goodCutoff = (int) Math.ceil(totalAlternatives / 2.0);
        if (rankPosition <= goodCutoff) {
            return "Performa Baik";
        }
        return "Perlu Pemantauan";
    }

    private boolean isWeakerCriterion(
            int altIdx,
            int candidateIdx,
            int currentWeakestIdx,
            List<CriterionWeightRow> smartWeights,
            double[][] decisionMatrix,
            double[][] normalizedMatrix) {
        double candidateR = normalizedMatrix[altIdx][candidateIdx];
        double weakestR = normalizedMatrix[altIdx][currentWeakestIdx];
        if (Math.abs(candidateR - weakestR) > TIE_EPSILON) {
            return candidateR < weakestR;
        }

        Criterion candidateCrit = smartWeights.get(candidateIdx).getCriterion();
        Criterion weakestCrit = smartWeights.get(currentWeakestIdx).getCriterion();
        double candidateDisadvantage = candidateCrit.getType() == CriterionType.BENEFIT
                ? -decisionMatrix[altIdx][candidateIdx]
                : decisionMatrix[altIdx][candidateIdx];
        double weakestDisadvantage = weakestCrit.getType() == CriterionType.BENEFIT
                ? -decisionMatrix[altIdx][currentWeakestIdx]
                : decisionMatrix[altIdx][currentWeakestIdx];
        if (Math.abs(candidateDisadvantage - weakestDisadvantage) > TIE_EPSILON) {
            return candidateDisadvantage > weakestDisadvantage;
        }

        double diffWeight = smartWeights.get(candidateIdx).getNormalizedWeight()
                - smartWeights.get(currentWeakestIdx).getNormalizedWeight();
        if (Math.abs(diffWeight) > TIE_EPSILON) {
            return diffWeight > 0;
        }
        return candidateCrit.getCode().compareToIgnoreCase(weakestCrit.getCode()) < 0;
    }

    private Map<String, EvaluationScore> buildScoreLookup(List<EvaluationScore> scores) {
        Map<String, EvaluationScore> map = new HashMap<>(scores.size() * 2);
        for (EvaluationScore score : scores) {
            map.put(cellKey(score.getAlternativeId(), score.getCriterionId()), score);
        }
        return map;
    }

    private static String cellKey(long alternativeId, long criterionId) {
        return alternativeId + ":" + criterionId;
    }

    private static final class AlternativeSummary {
        final ServiceAlternative alternative;
        final double preferenceScore;
        final double averageRawScore;
        final String weakestCode;
        final String weakestName;
        final double weakestRawScore;
        final double weakestNormalizedScore;

        AlternativeSummary(ServiceAlternative alternative, double preferenceScore, double averageRawScore,
                           String weakestCode, String weakestName,
                           double weakestRawScore, double weakestNormalizedScore) {
            this.alternative = alternative;
            this.preferenceScore = preferenceScore;
            this.averageRawScore = averageRawScore;
            this.weakestCode = weakestCode;
            this.weakestName = weakestName;
            this.weakestRawScore = weakestRawScore;
            this.weakestNormalizedScore = weakestNormalizedScore;
        }
    }
}
