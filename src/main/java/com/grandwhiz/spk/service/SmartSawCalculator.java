package com.grandwhiz.spk.service;

import com.grandwhiz.spk.model.PeriodWeight;
import com.grandwhiz.spk.model.QualityCategory;
import com.grandwhiz.spk.model.SawCalculationDetail;
import com.grandwhiz.spk.model.SawCalculationRun;
import com.grandwhiz.spk.model.ServqualCriterion;
import com.grandwhiz.spk.model.SmartSawOutput;
import com.grandwhiz.spk.model.UnitRawAggregate;
import com.grandwhiz.spk.util.CalculationException;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.grandwhiz.spk.util.ValidationException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Mesin kalkulator matematis murni metode SMART (normalisasi bobot C1-C5) dan SAW (all-BENEFIT),
 * lengkap dengan aturan tie-breaking BAB III dan pemetaan 5 Kategori Mutu Absolut Tabel 2.3.
 */
public class SmartSawCalculator {

    private static final double TIE_TOLERANCE = 0.00005;

    /**
     * Memvalidasi bobot mentah bilangan bulat 1-100 untuk 5 dimensi SERVQUAL dan menghitung Wj (Persamaan 3.1).
     */
    public List<PeriodWeight> normalizeWeights(long periodId, List<ServqualCriterion> criteria, int[] rawWeights1to100) {
        if (criteria == null || criteria.size() != 5) {
            throw new ValidationException("Lima aspek penilaian standar (C1-C5) wajib tersedia.");
        }
        if (rawWeights1to100 == null || rawWeights1to100.length != 5) {
            throw new ValidationException("Lima nilai bobot prioritas wajib diisi.");
        }
        long sumRaw = 0L;
        for (int i = 0; i < 5; i++) {
            int w = rawWeights1to100[i];
            if (w < 1 || w > 100) {
                throw new ValidationException(
                        "Nilai bobot aspek " + criteria.get(i).code()
                                + " harus bilangan bulat antara 1 sampai 100 (diterima: " + w + ").");
            }
            sumRaw += w;
        }
        if (sumRaw <= 0) {
            throw new ValidationException("Total nilai bobot prioritas harus lebih besar dari nol.");
        }

        List<PeriodWeight> result = new ArrayList<>(5);
        for (int i = 0; i < 5; i++) {
            ServqualCriterion c = criteria.get(i);
            double wNorm = (double) rawWeights1to100[i] / (double) sumRaw;
            result.add(new PeriodWeight(0L, periodId, c.id(), c.code(), c.name(), rawWeights1to100[i], wNorm));
        }
        return result;
    }

    /**
     * Menjalankan integrasi SMART-SAW lengkap sesuai Persamaan 3.1-3.4 dan aturan tie-breaking BAB III.
     */
    public SmartSawOutput calculate(
            List<UnitRawAggregate> rawAggregates,
            List<PeriodWeight> weights,
            SawCalculationRun runMeta) {
        if (rawAggregates == null || rawAggregates.size() < 2) {
            throw new ValidationException("Minimal dua unit layanan aktif dengan data kuesioner dibutuhkan untuk perhitungan penilaian.");
        }
        if (weights == null || weights.size() != 5) {
            throw new ValidationException("Bobot lima aspek penilaian (C1-C5) belum lengkap.");
        }

        List<PeriodWeight> normalizedWeights = recomputeNormalizedFromStored(weights);
        double[] colMax = new double[5];
        for (int j = 0; j < 5; j++) {
            double max = 0.0;
            for (UnitRawAggregate unit : rawAggregates) {
                if (unit.respondentCount() < 1) {
                    throw new ValidationException(
                            "Unit " + unit.unitCode() + " belum memiliki responden (minimal 1 responden).");
                }
                double val = unit.averagesArray()[j];
                if (val <= 0.0) {
                    throw new CalculationException(
                            "Rata-rata skor unit " + unit.unitCode() + " pada aspek C" + (j + 1) + " harus > 0.");
                }
                if (val > max) {
                    max = val;
                }
            }
            colMax[j] = max;
        }

        List<ScoredUnit> scored = new ArrayList<>(rawAggregates.size());
        for (UnitRawAggregate u : rawAggregates) {
            double[] avgs = u.averagesArray();
            double[] norms = new double[5];
            double vi = 0.0;
            double weightedRawSum = 0.0;
            for (int j = 0; j < 5; j++) {
                norms[j] = avgs[j] / colMax[j];
                double wj = normalizedWeights.get(j).normalizedWeight();
                vi += wj * norms[j];
                weightedRawSum += wj * avgs[j];
            }
            String weakestCode = detectWeakestDimension(avgs, normalizedWeights);
            double overallMean = (avgs[0] + avgs[1] + avgs[2] + avgs[3] + avgs[4]) / 5.0;
            String qualityLabel = QualityCategory.fromScore(overallMean).getLabel();
            scored.add(new ScoredUnit(u, avgs, norms, vi, weightedRawSum, weakestCode, qualityLabel));
        }

        int dominantDimIdx = findHighestWeightIndex(normalizedWeights);
        scored.sort(buildTieBreakerComparator(dominantDimIdx));

        List<SawCalculationDetail> rankedDetails = new ArrayList<>(scored.size());
        double totalVi = 0.0;
        for (int i = 0; i < scored.size(); i++) {
            ScoredUnit s = scored.get(i);
            totalVi += s.preferenceScore;
            rankedDetails.add(new SawCalculationDetail(
                    0L,
                    runMeta != null ? runMeta.id() : 0L,
                    s.unit.serviceUnitId(),
                    s.unit.unitCode(),
                    s.unit.unitName(),
                    s.unit.respondentCount(),
                    s.avgs[0], s.avgs[1], s.avgs[2], s.avgs[3], s.avgs[4],
                    s.norms[0], s.norms[1], s.norms[2], s.norms[3], s.norms[4],
                    s.preferenceScore,
                    i + 1,
                    s.qualityCategory,
                    s.weakestCriteriaCode));
        }

        double avgPreference = totalVi / rankedDetails.size();
        return new SmartSawOutput(runMeta, normalizedWeights, colMax, rankedDetails, avgPreference);
    }

    private List<PeriodWeight> recomputeNormalizedFromStored(List<PeriodWeight> weights) {
        long sumRaw = 0L;
        for (PeriodWeight pw : weights) {
            if (pw.rawWeight() < 1 || pw.rawWeight() > 100) {
                throw new ValidationException(
                        "Nilai bobot " + pw.criteriaCode() + " harus berada pada rentang 1-100.");
            }
            sumRaw += pw.rawWeight();
        }
        List<PeriodWeight> out = new ArrayList<>(weights.size());
        for (PeriodWeight pw : weights) {
            double norm = (double) pw.rawWeight() / (double) sumRaw;
            out.add(new PeriodWeight(
                    pw.id(), pw.periodId(), pw.criteriaId(),
                    pw.criteriaCode(), pw.criteriaName(), pw.rawWeight(), norm));
        }
        return out;
    }

    /**
     * Aturan (2) BAB III [228]: dimensi terlemah berdasarkan skor rata-rata Xij terendah;
     * bila seri, prioritaskan dimensi dengan bobot SMART (Wj) lebih besar.
     */
    private static String detectWeakestDimension(double[] avgs, List<PeriodWeight> weights) {
        int weakestIdx = 0;
        for (int j = 1; j < 5; j++) {
            double diff = avgs[j] - avgs[weakestIdx];
            if (diff < -1e-9) {
                weakestIdx = j;
            } else if (Math.abs(diff) <= 1e-9
                    && weights.get(j).normalizedWeight() > weights.get(weakestIdx).normalizedWeight()) {
                weakestIdx = j;
            }
        }
        return weights.get(weakestIdx).criteriaCode();
    }

    private static int findHighestWeightIndex(List<PeriodWeight> weights) {
        int bestIdx = 0;
        for (int j = 1; j < weights.size(); j++) {
            if (weights.get(j).normalizedWeight() > weights.get(bestIdx).normalizedWeight()) {
                bestIdx = j;
            }
        }
        return bestIdx;
    }

    /**
     * Aturan (1) BAB III [228]: urutkan Vi menurun; bila |Va - Vb| <= 0.00005 (seri 4 desimal),
     * prioritaskan jumlah skor mentah terbobot (Sum Wj*Xij) lebih besar, lalu skor Xij pada bobot Wj terbesar.
     */
    private static Comparator<ScoredUnit> buildTieBreakerComparator(int dominantDimIdx) {
        return (a, b) -> {
            String fmtA = NumberFormatUtil.formatDecimal4(a.preferenceScore);
            String fmtB = NumberFormatUtil.formatDecimal4(b.preferenceScore);
            if (!fmtA.equals(fmtB) && Math.abs(a.preferenceScore - b.preferenceScore) > TIE_TOLERANCE) {
                return Double.compare(b.preferenceScore, a.preferenceScore);
            }
            int weightedCmp = Double.compare(b.weightedRawSum, a.weightedRawSum);
            if (Math.abs(b.weightedRawSum - a.weightedRawSum) > 1e-9 && weightedCmp != 0) {
                return weightedCmp;
            }
            int domCmp = Double.compare(b.avgs[dominantDimIdx], a.avgs[dominantDimIdx]);
            if (Math.abs(b.avgs[dominantDimIdx] - a.avgs[dominantDimIdx]) > 1e-9 && domCmp != 0) {
                return domCmp;
            }
            return a.unit.unitCode().compareToIgnoreCase(b.unit.unitCode());
        };
    }

    private record ScoredUnit(
            UnitRawAggregate unit,
            double[] avgs,
            double[] norms,
            double preferenceScore,
            double weightedRawSum,
            String weakestCriteriaCode,
            String qualityCategory
    ) {
    }
}
