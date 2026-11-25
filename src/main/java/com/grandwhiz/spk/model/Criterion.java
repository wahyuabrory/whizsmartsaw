package com.grandwhiz.spk.model;

/**
 * Entitas domain kriteria SERVQUAL dan bobot SMART.
 */
public class Criterion {

    private long id;
    private String code;
    private String name;
    private String description;
    private CriterionType type;
    private double rawWeight;
    private double normalizedWeight;
    private boolean active;

    public Criterion() {
    }

    public Criterion(long id, String code, String name, String description,
                     CriterionType type, double rawWeight, double normalizedWeight, boolean active) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.description = description;
        this.type = type;
        this.rawWeight = rawWeight;
        this.normalizedWeight = normalizedWeight;
        this.active = active;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public CriterionType getType() {
        return type;
    }

    public void setType(CriterionType type) {
        this.type = type;
    }

    public double getRawWeight() {
        return rawWeight;
    }

    public void setRawWeight(double rawWeight) {
        this.rawWeight = rawWeight;
    }

    public double getNormalizedWeight() {
        return normalizedWeight;
    }

    public void setNormalizedWeight(double normalizedWeight) {
        this.normalizedWeight = normalizedWeight;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
