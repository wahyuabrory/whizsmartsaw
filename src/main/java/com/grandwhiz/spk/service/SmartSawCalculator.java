package com.grandwhiz.spk.service;

import com.grandwhiz.spk.model.PeriodWeight;
import com.grandwhiz.spk.model.SawCalculationCriterionValue;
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
 * Mesin kalkulator matematis metode SMART (normalisasi bobot) dan SAW (dinamis >= 2 kriteria Benefit & Cost),
 * lengkap dengan aturan tie-breaking BAB III.
 */
public class SmartSawCalculator {

    private static final double TIE_TOLERANCE = 0.00005;

    /**
     * Memvalidasi bobot mentah bilangan bulat 1-100 untuk minimal 2 kriteria aktif dan menghitung Wj.
     */
    public List<PeriodWeight> normalizeWeights(long periodId, List<ServqualCriterion> criteria, int[] rawWeights1to100) {
        if (criteria == null || criteria.size() < 2) {
            throw new ValidationException("Minimal dua kriteria penilaian aktif wajib tersedia.");
        }
        if (rawWeights1to100 == null || rawWeights1to100.length != criteria.size()) {
            throw new ValidationException("Jumlah nilai bobot prioritas harus sesuai dengan jumlah kriteria aktif (" + criteria.size() + ").");
        }
        long sumRaw = 0L;
        for (int i = 0; i < criteria.size(); i++) {
            int w = rawWeights1to100[i];
            if (w < 1 || w > 100) {
                throw new ValidationException(
                        "Nilai bobot kriteria " + criteria.get(i).code()
                                + " harus bilangan bulat antara 1 sampai 100 (diterima: " + w + ").");
            }
            sumRaw += w;
        }
        if (sumRaw <= 0) {
            throw new ValidationException("Total nilai bobot prioritas harus lebih besar dari nol.");
        }

        List<PeriodWeight> result = new ArrayList<>(criteria.size());
        for (int i = 0; i < criteria.size(); i++) {
            ServqualCriterion c = criteria.get(i);
            double wNorm = (double) rawWeights1to100[i] / (double) sumRaw;
            result.add(new PeriodWeight(
                    0L, periodId, c.id(), c.code(), c.name(), c.attributeType(), rawWeights1to100[i], wNorm));
        }
        return result;
    }

    /**
     * Menghitung pratinjau proporsi bobot dari daftar {@code defaultWeight} pada master kriteria.
     */
    public List<PeriodWeight> normalizeDefaultWeights(List<ServqualCriterion> criteria) {
        if (criteria == null || criteria.isEmpty()) {
            return List.of();
        }
        int[] raw = criteria.stream().mapToInt(ServqualCriterion::defaultWeight).toArray();
        if (criteria.size() == 1) {
            ServqualCriterion c = criteria.getFirst();
            return List.of(new PeriodWeight(0L, 0L, c.id(), c.code(), c.name(), c.attributeType(), c.defaultWeight(), 1.0));
        }
        return normalizeWeights(0L, criteria, raw);
    }

    /**
     * Menjalankan integrasi SMART-SAW lengkap dengan dukungan normalisasi BENEFIT (Xij/max) dan COST (min/Xij).
     */
    public SmartSawOutput calculate(
            List<UnitRawAggregate> rawAggregates,
            List<PeriodWeight> weights,
            SawCalculationRun runMeta) {
        if (rawAggregates == null || rawAggregates.size() < 2) {
            throw new ValidationException("Minimal dua unit layanan aktif dengan data kuesioner dibutuhkan untuk perhitungan penilaian.");
        }
        if (weights == null || weights.size() < 2) {
            throw new ValidationException("Minimal dua bobot kriteria penilaian aktif harus tersedia.");
        }

        int m = weights.size();
        List<PeriodWeight> normalizedWeights = recomputeNormalizedFromStored(weights);
        double[] colExtremes = new double[m];

        for (int j = 0; j < m; j++) {
            PeriodWeight w = normalizedWeights.get(j);
            boolean isCost = w.isCost();
            double extreme = isCost ? Double.MAX_VALUE : 0.0;
            for (UnitRawAggregate unit : rawAggregates) {
                if (unit.respondentCount() < 1) {
                    throw new ValidationException(
                            "Unit " + unit.unitCode() + " belum memiliki responden (minimal 1 responden).");
                }
                double[] avgs = unit.averagesForWeights(normalizedWeights);
                double val = avgs[j];
                if (val <= 0.0) {
                    throw new CalculationException(
                            "Rata-rata skor unit " + unit.unitCode() + " pada kriteria " + w.criteriaCode() + " harus > 0.");
                }
                if (isCost) {
                    if (val < extreme) {
                        extreme = val;
                    }
                } else if (val > extreme) {
                    extreme = val;
                }
            }
            colExtremes[j] = extreme;
        }

        List<ScoredUnit> scored = new ArrayList<>(rawAggregates.size());
        for (UnitRawAggregate u : rawAggregates) {
            double[] avgs = u.averagesForWeights(normalizedWeights);
            double[] norms = new double[m];
            double vi = 0.0;
            double weightedRawSum = 0.0;
            for (int j = 0; j < m; j++) {
                PeriodWeight w = normalizedWeights.get(j);
                norms[j] = w.isCost()
                        ? (colExtremes[j] / avgs[j])
                        : (avgs[j] / colExtremes[j]);
                double wj = w.normalizedWeight();
                double effectiveScore = w.isCost() ? (6.0 - avgs[j]) : avgs[j];
                vi += wj * norms[j];
                weightedRawSum += wj * effectiveScore;
            }
            String weakestCode = detectWeakestCriterion(avgs, normalizedWeights);
            scored.add(new ScoredUnit(u, avgs, norms, vi, weightedRawSum, weakestCode));
        }

        int dominantDimIdx = findHighestWeightIndex(normalizedWeights);
        scored.sort(buildTieBreakerComparator(dominantDimIdx, normalizedWeights.get(dominantDimIdx).isCost()));

        List<SawCalculationDetail> rankedDetails = new ArrayList<>(scored.size());
        double totalVi = 0.0;
        long runId = runMeta != null ? runMeta.id() : 0L;
        for (int i = 0; i < scored.size(); i++) {
            ScoredUnit s = scored.get(i);
            totalVi += s.preferenceScore;

            List<SawCalculationCriterionValue> critValues = new ArrayList<>(m);
            for (int j = 0; j < m; j++) {
                PeriodWeight w = normalizedWeights.get(j);
                critValues.add(new SawCalculationCriterionValue(
                        0L, 0L, w.criteriaId(), w.criteriaCode(), w.criteriaName(), w.attributeType(),
                        w.rawWeight(), w.normalizedWeight(), s.avgs[j], s.norms[j]));
            }

            rankedDetails.add(new SawCalculationDetail(
                    0L,
                    runId,
                    s.unit.serviceUnitId(),
                    s.unit.unitCode(),
                    s.unit.unitName(),
                    s.unit.respondentCount(),
                    slot(s.avgs, 0), slot(s.avgs, 1), slot(s.avgs, 2), slot(s.avgs, 3), slot(s.avgs, 4),
                    slot(s.norms, 0), slot(s.norms, 1), slot(s.norms, 2), slot(s.norms, 3), slot(s.norms, 4),
                    s.preferenceScore,
                    i + 1,
                    s.weakestCriteriaCode,
                    critValues));
        }

        double avgPreference = totalVi / rankedDetails.size();
        return new SmartSawOutput(runMeta, normalizedWeights, colExtremes, rankedDetails, avgPreference);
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
                    pw.criteriaCode(), pw.criteriaName(), pw.attributeType(), pw.rawWeight(), norm));
        }
        return out;
    }

    /**
     * Aspek terlemah: skor efektif terendah (untuk Benefit = Xij terendah; untuk Cost = (6 - Xij) terendah
     * yaitu Xij tertinggi); bila seri, prioritaskan kriteria dengan bobot SMART (Wj) lebih besar.
     */
    private static String detectWeakestCriterion(double[] avgs, List<PeriodWeight> weights) {
        int weakestIdx = 0;
        double weakestEff = effectiveLikert(avgs[0], weights.get(0));
        for (int j = 1; j < weights.size(); j++) {
            double eff = effectiveLikert(avgs[j], weights.get(j));
            double diff = eff - weakestEff;
            if (diff < -1e-9) {
                weakestIdx = j;
                weakestEff = eff;
            } else if (Math.abs(diff) <= 1e-9
                    && weights.get(j).normalizedWeight() > weights.get(weakestIdx).normalizedWeight()) {
                weakestIdx = j;
                weakestEff = eff;
            }
        }
        return weights.get(weakestIdx).criteriaCode();
    }

    private static double effectiveLikert(double rawAvg, PeriodWeight w) {
        return w.isCost() ? (6.0 - rawAvg) : rawAvg;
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

    private static Comparator<ScoredUnit> buildTieBreakerComparator(int dominantDimIdx, boolean dominantIsCost) {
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
            double domA = dominantIsCost ? (6.0 - a.avgs[dominantDimIdx]) : a.avgs[dominantDimIdx];
            double domB = dominantIsCost ? (6.0 - b.avgs[dominantDimIdx]) : b.avgs[dominantDimIdx];
            int domCmp = Double.compare(domB, domA);
            if (Math.abs(domB - domA) > 1e-9 && domCmp != 0) {
                return domCmp;
            }
            return a.unit.unitCode().compareToIgnoreCase(b.unit.unitCode());
        };
    }

    private static double slot(double[] arr, int idx) {
        return idx < arr.length ? arr[idx] : 0.0;
    }

    private record ScoredUnit(
            UnitRawAggregate unit,
            double[] avgs,
            double[] norms,
            double preferenceScore,
            double weightedRawSum,
            String weakestCriteriaCode
    ) {
    }
}
