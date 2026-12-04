package com.grandwhiz.spk.model;

import java.util.List;

/**
 * Ringkasan hasil parsing berkas impor kuesioner (.csv / .xlsx) untuk pratinjau dan penolakan atomik.
 */
public record ImportPreviewResult(
        SourceType sourceType,
        String fileName,
        List<ImportRowEntry> allRows,
        List<ImportRowEntry> validRows,
        List<String> errorMessages,
        int uniqueRespondentCount
) {
    public boolean hasErrors() {
        return !errorMessages.isEmpty();
    }

    public int totalDataRows() {
        return allRows.size();
    }
}
