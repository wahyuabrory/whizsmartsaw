package com.grandwhiz.spk.model;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Entitas domain periode evaluasi kepuasan pelanggan.
 */
public class EvaluationPeriod {

    private long id;
    private String periodCode;
    private String title;
    private LocalDate startDate;
    private LocalDate endDate;
    private boolean active;
    private Instant calculatedAt;

    public EvaluationPeriod() {
    }

    public EvaluationPeriod(long id, String periodCode, String title,
                            LocalDate startDate, LocalDate endDate, boolean active, Instant calculatedAt) {
        this.id = id;
        this.periodCode = periodCode;
        this.title = title;
        this.startDate = startDate;
        this.endDate = endDate;
        this.active = active;
        this.calculatedAt = calculatedAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getPeriodCode() {
        return periodCode;
    }

    public void setPeriodCode(String periodCode) {
        this.periodCode = periodCode;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getCalculatedAt() {
        return calculatedAt;
    }

    public void setCalculatedAt(Instant calculatedAt) {
        this.calculatedAt = calculatedAt;
    }

    public String getDisplayLabel() {
        if (periodCode != null && !periodCode.isBlank()) {
            return periodCode + " — " + title;
        }
        return title != null ? title : "";
    }

    @Override
    public String toString() {
        return getDisplayLabel();
    }
}
