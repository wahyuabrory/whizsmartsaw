package com.grandwhiz.spk.model;

import java.util.List;

/**
 * DTO lengkap hasil perhitungan 4 tahap SMART-SAW untuk transparansi UI, PDF, dan persistensi.
 */
public class SmartSawCalculationOutput {

    public static class CriterionWeightRow {
        private final Criterion criterion;
        private final double rawWeight;
        private final double normalizedWeight;

        public CriterionWeightRow(Criterion criterion, double rawWeight, double normalizedWeight) {
            this.criterion = criterion;
            this.rawWeight = rawWeight;
            this.normalizedWeight = normalizedWeight;
        }

        public Criterion getCriterion() {
            return criterion;
        }

        public double getRawWeight() {
            return rawWeight;
        }

        public double getNormalizedWeight() {
            return normalizedWeight;
        }
    }

    public static class RankedAlternativeRow {
        private final ServiceAlternative alternative;
        private final double preferenceScore;
        private final int rankPosition;
        private final String statusLabel;
        private final String weakestCriterionCode;
        private final String weakestCriterionName;
        private final double weakestCriterionScore;
        private final double weakestNormalizedScore;
        private final double averageRawScore;

        public RankedAlternativeRow(ServiceAlternative alternative, double preferenceScore, int rankPosition,
                                    String statusLabel, String weakestCriterionCode, String weakestCriterionName,
                                    double weakestCriterionScore, double weakestNormalizedScore,
                                    double averageRawScore) {
            this.alternative = alternative;
            this.preferenceScore = preferenceScore;
            this.rankPosition = rankPosition;
            this.statusLabel = statusLabel;
            this.weakestCriterionCode = weakestCriterionCode;
            this.weakestCriterionName = weakestCriterionName;
            this.weakestCriterionScore = weakestCriterionScore;
            this.weakestNormalizedScore = weakestNormalizedScore;
            this.averageRawScore = averageRawScore;
        }

        public ServiceAlternative getAlternative() {
            return alternative;
        }

        public double getPreferenceScore() {
            return preferenceScore;
        }

        public int getRankPosition() {
            return rankPosition;
        }

        public String getStatusLabel() {
            return statusLabel;
        }

        public String getWeakestCriterionCode() {
            return weakestCriterionCode;
        }

        public String getWeakestCriterionName() {
            return weakestCriterionName;
        }

        public double getWeakestCriterionScore() {
            return weakestCriterionScore;
        }

        public double getWeakestNormalizedScore() {
            return weakestNormalizedScore;
        }

        public double getAverageRawScore() {
            return averageRawScore;
        }
    }

    private final List<CriterionWeightRow> smartWeights;
    private final List<ServiceAlternative> alternatives;
    private final double[][] decisionMatrix;
    private final int[][] respondentCounts;
    private final double[] columnExtremes;
    private final double[][] normalizedMatrix;
    private final List<RankedAlternativeRow> rankedAlternatives;
    private final String smartWeightsSnapshotJson;

    public SmartSawCalculationOutput(List<CriterionWeightRow> smartWeights,
                                     List<ServiceAlternative> alternatives,
                                     double[][] decisionMatrix,
                                     int[][] respondentCounts,
                                     double[] columnExtremes,
                                     double[][] normalizedMatrix,
                                     List<RankedAlternativeRow> rankedAlternatives,
                                     String smartWeightsSnapshotJson) {
        this.smartWeights = List.copyOf(smartWeights);
        this.alternatives = List.copyOf(alternatives);
        this.decisionMatrix = decisionMatrix;
        this.respondentCounts = respondentCounts;
        this.columnExtremes = columnExtremes;
        this.normalizedMatrix = normalizedMatrix;
        this.rankedAlternatives = List.copyOf(rankedAlternatives);
        this.smartWeightsSnapshotJson = smartWeightsSnapshotJson;
    }

    public List<CriterionWeightRow> getSmartWeights() {
        return smartWeights;
    }

    public List<ServiceAlternative> getAlternatives() {
        return alternatives;
    }

    public double[][] getDecisionMatrix() {
        return decisionMatrix;
    }

    public int[][] getRespondentCounts() {
        return respondentCounts;
    }

    public double[] getColumnExtremes() {
        return columnExtremes;
    }

    public double[][] getNormalizedMatrix() {
        return normalizedMatrix;
    }

    public List<RankedAlternativeRow> getRankedAlternatives() {
        return rankedAlternatives;
    }

    public String getSmartWeightsSnapshotJson() {
        return smartWeightsSnapshotJson;
    }
}
