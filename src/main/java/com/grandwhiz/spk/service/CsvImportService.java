package com.grandwhiz.spk.service;

import com.grandwhiz.spk.model.Criterion;
import com.grandwhiz.spk.model.EvaluationScore;
import com.grandwhiz.spk.model.ServiceAlternative;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.grandwhiz.spk.util.ValidationException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Layanan impor data kuesioner responden berformat CSV dan pembuatan template CSV baku.
 */
public class CsvImportService {

    public static final class CsvImportPreview {
        private final List<EvaluationScore> aggregatedScores;
        private final int totalDataRows;
        private final int validRows;
        private final List<String> errors;

        public CsvImportPreview(
                List<EvaluationScore> aggregatedScores,
                int totalDataRows,
                int validRows,
                List<String> errors) {
            this.aggregatedScores = List.copyOf(aggregatedScores);
            this.totalDataRows = totalDataRows;
            this.validRows = validRows;
            this.errors = List.copyOf(errors);
        }

        public List<EvaluationScore> getAggregatedScores() {
            return aggregatedScores;
        }

        public int getTotalDataRows() {
            return totalDataRows;
        }

        public int getValidRows() {
            return validRows;
        }

        public List<String> getErrors() {
            return errors;
        }

        public boolean hasErrors() {
            return !errors.isEmpty();
        }
    }

    public CsvImportPreview parseAndAggregate(
            Path csvPath,
            long periodId,
            List<ServiceAlternative> activeAlternatives,
            List<Criterion> activeCriteria) {
        if (csvPath == null || !Files.isRegularFile(csvPath)) {
            throw new ValidationException("Berkas CSV tidak ditemukan.");
        }
        try (BufferedReader reader = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8)) {
            return parseAndAggregate(reader, periodId, activeAlternatives, activeCriteria);
        } catch (IOException ex) {
            throw new ValidationException("Gagal membaca berkas CSV: " + ex.getMessage(), ex);
        }
    }

    public CsvImportPreview parseAndAggregate(
            Reader reader,
            long periodId,
            List<ServiceAlternative> activeAlternatives,
            List<Criterion> activeCriteria) {
        if (activeAlternatives == null || activeAlternatives.isEmpty()) {
            throw new ValidationException("Daftar alternatif layanan aktif kosong.");
        }
        if (activeCriteria == null || activeCriteria.isEmpty()) {
            throw new ValidationException("Daftar kriteria aktif kosong.");
        }

        Map<String, ServiceAlternative> altByCode = new HashMap<>();
        for (ServiceAlternative alt : activeAlternatives) {
            altByCode.put(alt.getCode().trim().toUpperCase(Locale.ROOT), alt);
        }

        try (BufferedReader br = reader instanceof BufferedReader b ? b : new BufferedReader(reader)) {
            String headerLine = br.readLine();
            while (headerLine != null && headerLine.isBlank()) {
                headerLine = br.readLine();
            }
            if (headerLine == null) {
                throw new ValidationException("Berkas CSV kosong dan tidak memiliki baris header.");
            }
            headerLine = stripBom(headerLine);

            char delimiter = detectDelimiter(headerLine);
            String[] headers = splitLine(headerLine, delimiter);
            Map<String, Integer> headerIndex = new LinkedHashMap<>();
            for (int i = 0; i < headers.length; i++) {
                String cleanCol = headers[i].trim().toUpperCase(Locale.ROOT);
                if (!cleanCol.isEmpty()) {
                    headerIndex.putIfAbsent(cleanCol, i);
                }
            }

            Integer altColIdx = headerIndex.get("ALTERNATIVE_CODE");
            if (altColIdx == null) {
                throw new ValidationException("Header CSV wajib memiliki kolom 'alternative_code'.");
            }

            Map<Long, Integer> critColMap = new LinkedHashMap<>();
            for (Criterion crit : activeCriteria) {
                Integer idx = headerIndex.get(crit.getCode().trim().toUpperCase(Locale.ROOT));
                if (idx == null) {
                    throw new ValidationException(
                            "Header CSV tidak memiliki kolom kriteria aktif '" + crit.getCode() + "'.");
                }
                critColMap.put(crit.getId(), idx);
            }

            Map<String, CellAccumulator> accumulators = new LinkedHashMap<>();
            List<String> errors = new ArrayList<>();
            int totalDataRows = 0;
            int validRows = 0;
            int lineNumber = 1;

            String line;
            while ((line = br.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                totalDataRows++;
                String[] cells = splitLine(line, delimiter);
                if (cells.length <= altColIdx) {
                    errors.add("Baris " + lineNumber + ": jumlah kolom tidak mencukupi.");
                    continue;
                }

                String rawAltCode = cells[altColIdx].trim().toUpperCase(Locale.ROOT);
                ServiceAlternative alt = altByCode.get(rawAltCode);
                if (alt == null) {
                    errors.add("Baris " + lineNumber + ": kode alternatif '" + rawAltCode + "' tidak dikenal atau tidak aktif.");
                    continue;
                }

                Map<Long, Double> rowValues = new LinkedHashMap<>();
                boolean rowFailed = false;
                for (Criterion crit : activeCriteria) {
                    int colIdx = critColMap.get(crit.getId());
                    if (colIdx >= cells.length) {
                        errors.add("Baris " + lineNumber + ": kolom '" + crit.getCode() + "' tidak ditemukan.");
                        rowFailed = true;
                        break;
                    }
                    String rawVal = cells[colIdx].trim();
                    if (rawVal.isEmpty()) {
                        errors.add("Baris " + lineNumber + ": nilai kolom '" + crit.getCode() + "' kosong.");
                        rowFailed = true;
                        break;
                    }
                    double numeric;
                    try {
                        String normalizedNumber = delimiter == ';' ? rawVal.replace(',', '.') : rawVal;
                        numeric = Double.parseDouble(normalizedNumber);
                    } catch (NumberFormatException ex) {
                        errors.add("Baris " + lineNumber + ": nilai '" + rawVal + "' pada kolom '"
                                + crit.getCode() + "' bukan angka valid.");
                        rowFailed = true;
                        break;
                    }
                    if (Double.isNaN(numeric) || Double.isInfinite(numeric)
                            || numeric < SmartSawCalculatorService.MIN_SCORE
                            || numeric > SmartSawCalculatorService.MAX_SCORE) {
                        errors.add("Baris " + lineNumber + ": nilai " + rawVal + " pada kolom '"
                                + crit.getCode() + "' di luar rentang 1.00 - 5.00.");
                        rowFailed = true;
                        break;
                    }
                    rowValues.put(crit.getId(), numeric);
                }

                if (rowFailed) {
                    continue;
                }

                validRows++;
                for (Map.Entry<Long, Double> entry : rowValues.entrySet()) {
                    String key = alt.getId() + ":" + entry.getKey();
                    CellAccumulator acc = accumulators.computeIfAbsent(
                            key, k -> new CellAccumulator(alt.getId(), entry.getKey()));
                    acc.add(entry.getValue());
                }
            }

            if (totalDataRows == 0 && errors.isEmpty()) {
                errors.add("Berkas CSV tidak berisi baris data responden.");
            }

            List<EvaluationScore> aggregated = new ArrayList<>();
            for (ServiceAlternative alt : activeAlternatives) {
                for (Criterion crit : activeCriteria) {
                    CellAccumulator acc = accumulators.get(alt.getId() + ":" + crit.getId());
                    if (acc != null && acc.count > 0) {
                        double avg = NumberFormatUtil.round(acc.sum / acc.count, 2);
                        aggregated.add(new EvaluationScore(0, periodId, alt.getId(), crit.getId(), avg, acc.count));
                    }
                }
            }

            return new CsvImportPreview(aggregated, totalDataRows, validRows, errors);
        } catch (IOException ex) {
            throw new ValidationException("Gagal membaca data CSV: " + ex.getMessage(), ex);
        }
    }

    public String generateCsvTemplate(List<Criterion> activeCriteria, List<ServiceAlternative> activeAlternatives) {
        if (activeCriteria == null || activeCriteria.isEmpty()) {
            throw new ValidationException("Tidak ada kriteria aktif untuk membuat template CSV.");
        }
        StringBuilder sb = new StringBuilder();
        sb.append("respondent_id,alternative_code");
        for (Criterion c : activeCriteria) {
            sb.append(',').append(c.getCode());
        }
        sb.append('\n');

        int sampleIndex = 1;
        if (activeAlternatives != null) {
            for (ServiceAlternative alt : activeAlternatives) {
                sb.append("R").append(String.format("%03d", sampleIndex++)).append(',').append(alt.getCode());
                for (int j = 0; j < activeCriteria.size(); j++) {
                    sb.append(",4.00");
                }
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    public void writeCsvTemplate(
            Path targetPath,
            List<Criterion> activeCriteria,
            List<ServiceAlternative> activeAlternatives) {
        String content = generateCsvTemplate(activeCriteria, activeAlternatives);
        try {
            Path parent = targetPath.toAbsolutePath().normalize().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(targetPath, content, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new ValidationException("Gagal menulis template CSV ke " + targetPath + ": " + ex.getMessage(), ex);
        }
    }

    private String stripBom(String line) {
        if (line != null && !line.isEmpty() && line.charAt(0) == '\uFEFF') {
            return line.substring(1);
        }
        return line;
    }

    private char detectDelimiter(String headerLine) {
        int commas = 0;
        int semicolons = 0;
        for (int i = 0; i < headerLine.length(); i++) {
            char ch = headerLine.charAt(i);
            if (ch == ',') {
                commas++;
            } else if (ch == ';') {
                semicolons++;
            }
        }
        return semicolons > commas ? ';' : ',';
    }

    private String[] splitLine(String line, char delimiter) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == delimiter && !inQuotes) {
                tokens.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        tokens.add(current.toString());
        return tokens.toArray(new String[0]);
    }

    private static final class CellAccumulator {
        final long alternativeId;
        final long criterionId;
        double sum = 0.0;
        int count = 0;

        CellAccumulator(long alternativeId, long criterionId) {
            this.alternativeId = alternativeId;
            this.criterionId = criterionId;
        }

        void add(double value) {
            this.sum += value;
            this.count++;
        }
    }
}
