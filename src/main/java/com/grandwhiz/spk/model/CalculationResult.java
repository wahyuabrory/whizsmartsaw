package com.grandwhiz.spk.model;

/**
 * Entitas hasil perhitungan preferensi akhir SAW dan peringkat tiap alternatif pada suatu periode.
 */
public class CalculationResult {

    private long id;
    private long periodId;
    private long alternativeId;
    private double preferenceScore;
    private int rankPosition;
    private String statusLabel;
    private String weakestCriterionCode;
    private double weakestCriterionScore;
    private String smartWeightsSnapshotJson;

    public CalculationResult() {
    }

    public CalculationResult(long id, long periodId, long alternativeId, double preferenceScore,
                             int rankPosition, String statusLabel, String weakestCriterionCode,
                             double weakestCriterionScore, String smartWeightsSnapshotJson) {
        this.id = id;
        this.periodId = periodId;
        this.alternativeId = alternativeId;
        this.preferenceScore = preferenceScore;
        this.rankPosition = rankPosition;
        this.statusLabel = statusLabel;
        this.weakestCriterionCode = weakestCriterionCode;
        this.weakestCriterionScore = weakestCriterionScore;
        this.smartWeightsSnapshotJson = smartWeightsSnapshotJson;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getPeriodId() {
        return periodId;
    }

    public void setPeriodId(long periodId) {
        this.periodId = periodId;
    }

    public long getAlternativeId() {
        return alternativeId;
    }

    public void setAlternativeId(long alternativeId) {
        this.alternativeId = alternativeId;
    }

    public double getPreferenceScore() {
        return preferenceScore;
    }

    public void setPreferenceScore(double preferenceScore) {
        this.preferenceScore = preferenceScore;
    }

    public int getRankPosition() {
        return rankPosition;
    }

    public void setRankPosition(int rankPosition) {
        this.rankPosition = rankPosition;
    }

    public String getStatusLabel() {
        return statusLabel;
    }

    public void setStatusLabel(String statusLabel) {
        this.statusLabel = statusLabel;
    }

    public String getWeakestCriterionCode() {
        return weakestCriterionCode;
    }

    public void setWeakestCriterionCode(String weakestCriterionCode) {
        this.weakestCriterionCode = weakestCriterionCode;
    }

    public double getWeakestCriterionScore() {
        return weakestCriterionScore;
    }

    public void setWeakestCriterionScore(double weakestCriterionScore) {
        this.weakestCriterionScore = weakestCriterionScore;
    }

    public String getSmartWeightsSnapshotJson() {
        return smartWeightsSnapshotJson;
    }

    public void setSmartWeightsSnapshotJson(String smartWeightsSnapshotJson) {
        this.smartWeightsSnapshotJson = smartWeightsSnapshotJson;
    }
}
