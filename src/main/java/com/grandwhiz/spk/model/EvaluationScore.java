package com.grandwhiz.spk.model;

/**
 * Entitas skor persepsi kinerja untuk pasangan (periode, alternatif, kriteria).
 */
public class EvaluationScore {

    private long id;
    private long periodId;
    private long alternativeId;
    private long criterionId;
    private double scoreValue;
    private int respondentCount;

    public EvaluationScore() {
    }

    public EvaluationScore(long id, long periodId, long alternativeId,
                           long criterionId, double scoreValue, int respondentCount) {
        this.id = id;
        this.periodId = periodId;
        this.alternativeId = alternativeId;
        this.criterionId = criterionId;
        this.scoreValue = scoreValue;
        this.respondentCount = respondentCount;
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

    public long getCriterionId() {
        return criterionId;
    }

    public void setCriterionId(long criterionId) {
        this.criterionId = criterionId;
    }

    public double getScoreValue() {
        return scoreValue;
    }

    public void setScoreValue(double scoreValue) {
        this.scoreValue = scoreValue;
    }

    public int getRespondentCount() {
        return respondentCount;
    }

    public void setRespondentCount(int respondentCount) {
        this.respondentCount = respondentCount;
    }
}
