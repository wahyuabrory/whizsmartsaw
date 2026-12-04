package com.grandwhiz.spk.model;

/**
 * Entitas record tabel {@code service_units} (Tabel 4.17).
 */
public record ServiceUnit(
        long id,
        String code,
        String name,
        String description,
        boolean active,
        int sortOrder
) {
    @Override
    public String toString() {
        return code + " - " + name;
    }
}
